package cl.tienda.productos.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.filter.OncePerRequestFilter;
import cl.tienda.productos.seguridad.ReglasAcceso.Regla;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

// Este microservicio también revisa el token JWT (además del Gateway): si alguien lo llama directo
// por su puerto, igual necesita sesión y permisos. Las reglas están en ReglasAcceso (iguales a las del Gateway).
// Rol "SERVICIO" = otro microservicio llamando por dentro (ver TokenServicio); se trata como ADMIN.
@Component
public class FiltroJwt extends OncePerRequestFilter {

    private final SecretKey clave;

    // Mismo secreto que en usuarios y api-gateway. Para cambiarlo: propiedad jwt.secret o variable JWT_SECRET.
    public FiltroJwt(@Value("${jwt.secret:clave-de-desarrollo-el-volcan-cambiala-1234567890}") String secreto) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        MultiValueMap<String, String> consulta = new LinkedMultiValueMap<>();
        peticion.getParameterMap().forEach((k, v) -> consulta.addAll(k, List.of(v)));
        Regla regla = ReglasAcceso.evaluar(peticion.getMethod(), peticion.getRequestURI(), consulta);

        Claims usuario = leerToken(peticion.getHeader("Authorization"));
        boolean admin = usuario != null && ("ADMIN".equals(usuario.get("rol")) || "SERVICIO".equals(usuario.get("rol")));

        switch (regla.tipo()) {
            case PUBLICO:
                break;
            case AUTENTICADO:
                if (usuario == null) { rechazar(respuesta, 401, "Debes iniciar sesión"); return; }
                break;
            case ADMIN:
                if (usuario == null) { rechazar(respuesta, 401, "Debes iniciar sesión"); return; }
                if (!admin) { rechazar(respuesta, 403, "Solo el administrador puede hacer esto"); return; }
                break;
            case PROPIO:
                if (usuario == null) { rechazar(respuesta, 401, "Debes iniciar sesión"); return; }
                if (!admin && !esDueno(usuario, regla)) {
                    rechazar(respuesta, 403, "No tienes permiso para ver o cambiar los datos de otro usuario");
                    return;
                }
                break;
        }
        cadena.doFilter(new ConIdentidad(peticion, usuario), respuesta);
    }

    private Claims leerToken(String cabecera) {
        if (cabecera == null || !cabecera.startsWith("Bearer ")) return null;
        try {
            return Jwts.parser().verifyWith(clave).build().parseSignedClaims(cabecera.substring(7).trim()).getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    private boolean esDueno(Claims usuario, Regla regla) {
        if (regla.usuarioId() != null) return String.valueOf(regla.usuarioId()).equals(usuario.getSubject());
        return regla.correo() != null && regla.correo().equalsIgnoreCase(String.valueOf(usuario.get("correo")));
    }

    private void rechazar(HttpServletResponse respuesta, int estado, String mensaje) throws IOException {
        respuesta.setStatus(estado);
        respuesta.setContentType("application/json;charset=UTF-8");
        respuesta.getWriter().write("{\"status\":" + estado + ",\"message\":\"" + mensaje + "\"}");
    }

    // Las cabeceras X-Usuario-* salen SIEMPRE del token verificado: lo que mande el cliente se ignora
    // (así, aunque llamen directo a este puerto, nadie puede hacerse pasar por otro usuario).
    private static class ConIdentidad extends HttpServletRequestWrapper {
        private final Claims usuario;

        ConIdentidad(HttpServletRequest peticion, Claims usuario) {
            super(peticion);
            this.usuario = usuario;
        }

        private boolean esDeIdentidad(String nombre) {
            return nombre != null && nombre.toLowerCase().startsWith("x-usuario-");
        }

        private String valor(String nombre) {
            if (usuario == null) return null;
            switch (nombre.toLowerCase()) {
                case "x-usuario-id": return usuario.getSubject();
                case "x-usuario-rol": return usuario.get("rol") == null ? null : usuario.get("rol").toString();
                case "x-usuario-correo": return usuario.get("correo") == null ? null : usuario.get("correo").toString();
                case "x-usuario-nombre":
                    return usuario.get("nombre") == null ? null : URLEncoder.encode(usuario.get("nombre").toString(), StandardCharsets.UTF_8);
                default: return null;
            }
        }

        @Override
        public String getHeader(String nombre) {
            return esDeIdentidad(nombre) ? valor(nombre) : super.getHeader(nombre);
        }

        @Override
        public Enumeration<String> getHeaders(String nombre) {
            if (!esDeIdentidad(nombre)) return super.getHeaders(nombre);
            String v = valor(nombre);
            return v == null ? Collections.emptyEnumeration() : Collections.enumeration(List.of(v));
        }
    }
}
