package cl.tienda.resenas.seguridad;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

// Cuando este microservicio llama a otro (por Eureka), lo hace con un token de "SERVICIO" firmado con el
// mismo secreto: dura 1 minuto y el otro microservicio lo acepta como si fuera un administrador.
@Component
public class TokenServicio {

    private final SecretKey clave;

    public TokenServicio(@Value("${jwt.secret:clave-de-desarrollo-el-volcan-cambiala-1234567890}") String secreto) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
    }

    public String generar() {
        return Jwts.builder()
                .subject("servicio")
                .claim("rol", "SERVICIO")
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(clave)
                .compact();
    }

    // Se usa en el cliente HTTP: agrega "Authorization: Bearer ..." a cada llamada interna.
    public ClientHttpRequestInterceptor interceptor() {
        return (peticion, cuerpo, ejecucion) -> {
            peticion.getHeaders().set("Authorization", "Bearer " + generar());
            return ejecucion.execute(peticion, cuerpo);
        };
    }
}
