package cl.partnercars.notificaciones;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;

final class TokenPruebas {

    static final String SECRETO = "clave-de-pruebas-con-mas-de-treinta-y-dos-caracteres";

    private TokenPruebas() {
    }

    static String admin() {
        return "Bearer " + generar("admin", "ROLE_ADMIN", 60);
    }

    static String usuario() {
        return "Bearer " + generar("cliente", "ROLE_USER", 60);
    }

    static String expirado() {
        return "Bearer " + generar("admin", "ROLE_ADMIN", -5);
    }

    private static String generar(String usuario, String rol, long minutosDeVigencia) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .issuer("auth-service")
                .subject(usuario)
                .claim("authorities", List.of(rol))
                .issuedAt(Date.from(ahora.minus(10, ChronoUnit.MINUTES)))
                .expiration(Date.from(ahora.plus(minutosDeVigencia, ChronoUnit.MINUTES)))
                .signWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}
