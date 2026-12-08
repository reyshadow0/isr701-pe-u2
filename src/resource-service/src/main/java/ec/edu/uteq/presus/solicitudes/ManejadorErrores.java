package ec.edu.uteq.presus.solicitudes;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Convierte cada error en un Problema (application/problem+json), el formato único de error del contrato. */
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorErrores.class);

    @ExceptionHandler(Problema.class)
    public ResponseEntity<Map<String, Object>> problema(Problema p, HttpServletRequest peticion) {
        return responder(p, peticion);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> datosInvalidos(MethodArgumentNotValidException e,
                                                              HttpServletRequest peticion) {
        List<Map<String, String>> errores = e.getBindingResult().getFieldErrors().stream()
                .map(f -> Map.of("campo", f.getField(), "mensaje", String.valueOf(f.getDefaultMessage())))
                .toList();
        String detalle = errores.stream().map(x -> "El campo " + x.get("campo") + " " + x.get("mensaje"))
                .collect(Collectors.joining("; ")) + ".";
        return responder(new Problema(400, "datos-invalidos", "Datos inválidos", detalle, errores), peticion);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> tipoIncorrecto(MethodArgumentTypeMismatchException e,
                                                              HttpServletRequest peticion) {
        String detalle = switch (e.getName()) {
            case "idSolicitud" -> "El identificador de la solicitud debe ser un UUID.";
            case "estado" -> "El estado indicado no es válido.";
            case "Idempotency-Key" -> "La cabecera Idempotency-Key debe ser un UUID.";
            default -> "El parámetro " + e.getName() + " no tiene el formato correcto.";
        };
        return responder(Problema.datosInvalidos(detalle), peticion);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> cuerpoIlegible(HttpMessageNotReadableException e,
                                                              HttpServletRequest peticion) {
        return responder(Problema.datosInvalidos(
                "El cuerpo no es un JSON válido o tiene un valor no permitido (por ejemplo, un estado que no existe)."),
                peticion);
    }

    /** La base no responde (experimento B2). El contrato solo declara 500 para fallas internas. */
    @ExceptionHandler({CannotCreateTransactionException.class, DataAccessException.class})
    public ResponseEntity<Map<String, Object>> baseNoDisponible(Exception e, HttpServletRequest peticion) {
        LOG.error("La base de datos no responde: {}", e.getMessage());
        return responder(Problema.errorInterno("La base de datos de solicitudes no responde. Inténtelo más tarde."),
                peticion);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> inesperado(Exception e, HttpServletRequest peticion) {
        LOG.error("Error inesperado", e);
        return responder(Problema.errorInterno("No se pudo completar la operación. Inténtelo más tarde."), peticion);
    }

    private static ResponseEntity<Map<String, Object>> responder(Problema p, HttpServletRequest peticion) {
        return ResponseEntity.status(p.getStatus())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(p.cuerpo(peticion.getRequestURI()));
    }
}
