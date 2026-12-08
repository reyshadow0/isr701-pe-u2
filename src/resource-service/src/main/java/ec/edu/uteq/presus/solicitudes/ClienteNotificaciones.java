package ec.edu.uteq.presus.solicitudes;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Avisa a notification-service cuando se crea una solicitud o cambia su estado (flujo 3 de la guía; en el
 * contrato es el evento EstadoCambiado). Si notification-service no responde en 2 s, la solicitud se guarda
 * igual y solo se anota el problema en el log. Es una degradación simple, no un circuit breaker.
 */
@Component
public class ClienteNotificaciones {

    private static final Logger LOG = LoggerFactory.getLogger(ClienteNotificaciones.class);

    private final RestClient cliente;

    public ClienteNotificaciones(@Value("${app.notificaciones.url}") String url) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
        fabrica.setReadTimeout(Duration.ofSeconds(2));
        this.cliente = RestClient.builder().baseUrl(url).requestFactory(fabrica).build();
    }

    public void avisar(String tipo, UUID solicitudId, String detalle, String token) {
        try {
            cliente.post().uri("/api/notifications")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", token)
                    .body(Map.of("tipo", tipo, "recursoId", solicitudId.toString(), "detalle", detalle))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            LOG.warn("No se pudo avisar a notification-service ({} de la solicitud {}): {}", tipo, solicitudId,
                    e.getMessage());
        }
    }
}
