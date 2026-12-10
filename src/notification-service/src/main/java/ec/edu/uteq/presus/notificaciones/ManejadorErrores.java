package ec.edu.uteq.presus.notificaciones;

import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Todos los errores salen con el mismo formato {status, data, message, timestamp}. */
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorErrores.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Respuesta<Void>> datosInvalidos(MethodArgumentNotValidException e) {
        String detalle = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return responder(400, "Datos inválidos: " + detalle);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Respuesta<Void>> peticionMal(Exception e) {
        return responder(400, "Petición mal formada");
    }

    @ExceptionHandler({CannotCreateTransactionException.class, DataAccessException.class})
    public ResponseEntity<Respuesta<Void>> baseNoDisponible(Exception e) {
        LOG.error("La base de datos no responde: {}", e.getMessage());
        return responder(503, "La base de datos de notificaciones no está disponible");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Respuesta<Void>> inesperado(Exception e) {
        LOG.error("Error inesperado", e);
        return responder(500, "Error interno del servidor");
    }

    private static ResponseEntity<Respuesta<Void>> responder(int codigo, String mensaje) {
        return ResponseEntity.status(codigo).body(Respuesta.de(codigo, null, mensaje));
    }
}
