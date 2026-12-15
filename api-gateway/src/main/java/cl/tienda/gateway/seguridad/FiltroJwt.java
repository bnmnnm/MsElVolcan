package cl.tienda.gateway.seguridad;

import cl.tienda.gateway.seguridad.ReglasAcceso.Regla;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

// Revisa el token JWT de TODAS las peticiones que pasan por el Gateway.
//  1) Quita cualquier cabecera X-Usuario-* que venga de afuera (para que nadie se haga pasar por otro).
//  2) Si trae un token válido, agrega X-Usuario-Id / -Rol / -Nombre / -Correo para los microservicios.
//  3) Aplica las reglas de ReglasAcceso: 401 si falta sesión, 403 si no tiene permiso.
@Component
public class FiltroJwt implements GlobalFilter, Ordered {

    private final SecretKey clave;

    public FiltroJwt(@Value("${jwt.secret}") String secreto) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest peticion = exchange.getRequest();
        Regla regla = ReglasAcceso.evaluar(peticion.getMethod().name(), peticion.getPath().value(), peticion.getQueryParams());

        Claims usuario = leerToken(peticion.getHeaders().getFirst("Authorization"));

        switch (regla.tipo()) {
            case PUBLICO:
                break;
            case AUTENTICADO:
                if (usuario == null) return rechazar(exchange, HttpStatus.UNAUTHORIZED, "Debes iniciar sesión");
                break;
            case ADMIN:
                if (usuario == null) return rechazar(exchange, HttpStatus.UNAUTHORIZED, "Debes iniciar sesión");
                if (!esAdmin(usuario)) return rechazar(exchange, HttpStatus.FORBIDDEN, "Solo el administrador puede hacer esto");
                break;
            case PROPIO:
                if (usuario == null) return rechazar(exchange, HttpStatus.UNAUTHORIZED, "Debes iniciar sesión");
                if (!esAdmin(usuario) && !esDueno(usuario, regla)) {
                    return rechazar(exchange, HttpStatus.FORBIDDEN, "No tienes permiso para ver o cambiar los datos de otro usuario");
                }
                break;
        }

        ServerHttpRequest saliente = peticion.mutate().headers(h -> {
            h.remove("X-Usuario-Id");
            h.remove("X-Usuario-Rol");
            h.remove("X-Usuario-Nombre");
            h.remove("X-Usuario-Correo");
            if (usuario != null) {
                h.set("X-Usuario-Id", usuario.getSubject());
                h.set("X-Usuario-Rol", String.valueOf(usuario.get("rol")));
                // Los nombres pueden llevar tildes o ñ: van codificados para que viajen bien en una cabecera.
                h.set("X-Usuario-Nombre", URLEncoder.encode(String.valueOf(usuario.get("nombre")), StandardCharsets.UTF_8));
                h.set("X-Usuario-Correo", String.valueOf(usuario.get("correo")));
            }
        }).build();
        return chain.filter(exchange.mutate().request(saliente).build());
    }

    // Devuelve los datos del token si la firma es válida y no venció; si no, null.
    Claims leerToken(String cabecera) {
        if (cabecera == null || !cabecera.startsWith("Bearer ")) {
            return null;
        }
        try {
            return Jwts.parser().verifyWith(clave).build().parseSignedClaims(cabecera.substring(7).trim()).getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    private boolean esAdmin(Claims usuario) {
        return "ADMIN".equals(usuario.get("rol"));
    }

    private boolean esDueno(Claims usuario, Regla regla) {
        if (regla.usuarioId() != null) {
            return String.valueOf(regla.usuarioId()).equals(usuario.getSubject());
        }
        return regla.correo() != null && regla.correo().equalsIgnoreCase(String.valueOf(usuario.get("correo")));
    }

    private Mono<Void> rechazar(ServerWebExchange exchange, HttpStatus estado, String mensaje) {
        exchange.getResponse().setStatusCode(estado);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String json = "{\"status\":" + estado.value() + ",\"message\":\"" + mensaje + "\"}";
        DataBuffer cuerpo = exchange.getResponse().bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8));
        return exchange.getResponse().writeWith(Mono.just(cuerpo));
    }

    // Se ejecuta antes que el enrutado y los demás filtros.
    @Override
    public int getOrder() {
        return -100;
    }
}
