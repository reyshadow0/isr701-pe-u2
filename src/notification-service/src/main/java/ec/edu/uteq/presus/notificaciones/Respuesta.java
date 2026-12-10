package ec.edu.uteq.presus.notificaciones;

import java.time.Instant;

/** Formato único de respuesta de la guía: {status, data, message, timestamp}. */
public record Respuesta<T>(int status, T data, String message, String timestamp) {

    public static <T> Respuesta<T> de(int status, T data, String message) {
        return new Respuesta<>(status, data, message, Instant.now().toString());
    }

    /** El mismo sobre escrito a mano, para el filtro de JWT. */
    public static String errorJson(int status, String message) {
        return "{\"status\":" + status + ",\"data\":null,\"message\":\"" + message.replace('"', '\'')
                + "\",\"timestamp\":\"" + Instant.now() + "\"}";
    }
}
