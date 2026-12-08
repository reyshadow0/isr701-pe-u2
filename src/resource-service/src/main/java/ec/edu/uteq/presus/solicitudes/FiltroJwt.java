package ec.edu.uteq.presus.solicitudes;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Revisa el JWT de cada petición a /api/v1/**. Lo firma auth-service con la misma clave (JWT_SECRET),
 * así que aquí se verifica sin llamar a otro servicio. Del token salen el id del usuario (sub), su rol,
 * su nombre y su correo.
 */
@Component
public class FiltroJwt extends OncePerRequestFilter {

    public static final String USUARIO = "usuario";

    private final SecretKey clave;

    public FiltroJwt(@Value("${app.jwt.secret}") String secreto) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/v1/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String cabecera = request.getHeader("Authorization");
        if (cabecera == null || !cabecera.startsWith("Bearer ")) {
            rechazar(request, response, "El token no está presente o ya venció.");
            return;
        }
        try {
            Claims datos = Jwts.parser().verifyWith(clave).build()
                    .parseSignedClaims(cabecera.substring(7)).getPayload();
            request.setAttribute(USUARIO, new UsuarioToken(UUID.fromString(datos.getSubject()),
                    datos.get("nombre", String.class), datos.get("correo", String.class),
                    datos.get("rol", String.class)));
        } catch (JwtException | IllegalArgumentException e) {
            rechazar(request, response, "El token no es válido o ya venció.");
            return;
        }
        chain.doFilter(request, response);
    }

    private void rechazar(HttpServletRequest request, HttpServletResponse response, String detalle)
            throws IOException {
        response.setStatus(401);
        response.setHeader("WWW-Authenticate", "Bearer error=\"invalid_token\"");
        response.setContentType("application/problem+json;charset=UTF-8");
        response.getWriter().write(Problema.noAutenticado(detalle).json(request.getRequestURI()));
    }
}
