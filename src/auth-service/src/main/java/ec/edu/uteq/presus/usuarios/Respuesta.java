package ec.edu.uteq.presus.usuarios;

import java.time.Instant;

/** Formato único de respuesta de la guía: {status, data, message, timestamp}. */
public record Respuesta<T>(int status, T data, String message, String timestamp) {

    public static <T> Respuesta<T> de(int status, T data, String message) {
        return new Respuesta<>(status, data, message, Instant.now().toString());
    }
}
