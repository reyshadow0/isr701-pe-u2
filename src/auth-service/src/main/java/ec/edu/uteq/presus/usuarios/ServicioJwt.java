package ec.edu.uteq.presus.usuarios;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Firma y verifica los JWT con HMAC (HS256, HS384 o HS512 según el largo de la clave). Los otros servicios
 * usan la misma clave (JWT_SECRET del .env) para verificar el token sin preguntarle a este servicio.
 * El token lleva sub = id del usuario (UUID), rol, nombre y correo: es lo que el contrato de Solicitudes
 * necesita para armar el objeto «estudiante».
 */
@Component
public class ServicioJwt {

    private final SecretKey clave;
    private final long segundosDeVida;

    public ServicioJwt(@Value("${app.jwt.secret}") String secreto,
                       @Value("${app.jwt.expiracion-segundos}") long segundosDeVida) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.segundosDeVida = segundosDeVida;
    }

    public String emitir(Usuario usuario) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .subject(usuario.getId().toString())
                .claim("rol", usuario.getRol())
                .claim("nombre", usuario.getNombre())
                .claim("correo", usuario.getCorreo())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plusSeconds(segundosDeVida)))
                .signWith(clave)
                .compact();
    }

    /** Lanza JwtException si la firma no coincide o el token venció. */
    public Claims verificar(String token) {
        return Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
    }

    public long getSegundosDeVida() {
        return segundosDeVida;
    }
}
