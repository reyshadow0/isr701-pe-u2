package ec.edu.uteq.presus.notificaciones;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Verifica el JWT en /api/notifications con la misma clave que usa auth-service para firmarlo. */
@Component
public class FiltroJwt extends OncePerRequestFilter {

    public static final String USUARIO = "usuario";

    private final SecretKey clave;

    public FiltroJwt(@Value("${app.jwt.secret}") String secreto) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/notifications");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String cabecera = request.getHeader("Authorization");
        if (cabecera == null || !cabecera.startsWith("Bearer ")) {
            rechazar(response, "Falta el token: envía Authorization: Bearer <token>");
            return;
        }
        try {
            String usuario = Jwts.parser().verifyWith(clave).build()
                    .parseSignedClaims(cabecera.substring(7)).getPayload().getSubject();
            request.setAttribute(USUARIO, usuario);
        } catch (JwtException | IllegalArgumentException e) {
            rechazar(response, "Token inválido o vencido");
            return;
        }
        chain.doFilter(request, response);
    }

    private void rechazar(HttpServletResponse response, String mensaje) throws IOException {
        response.setStatus(401);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(Respuesta.errorJson(401, mensaje));
    }
}
