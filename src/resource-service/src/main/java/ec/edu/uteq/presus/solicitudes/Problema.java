package ec.edu.uteq.presus.solicitudes;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Error en el formato del contrato: esquema Problema (RFC 9457, application/problem+json) con type, title,
 * status, detail, instance y, en validaciones, errores. Se agregan también message, data y timestamp,
 * los campos del formato común de la guía, para cumplir los dos documentos (el contrato no los prohíbe).
 */
public class Problema extends RuntimeException {

    public static final String BASE = "https://presustentaciones.uteq.edu.ec/problemas/";

    private final int status;
    private final String tipo;
    private final String titulo;
    private final transient List<Map<String, String>> errores;

    public Problema(int status, String tipo, String titulo, String detalle) {
        this(status, tipo, titulo, detalle, null);
    }

    public Problema(int status, String tipo, String titulo, String detalle, List<Map<String, String>> errores) {
        super(detalle);
        this.status = status;
        this.tipo = tipo;
        this.titulo = titulo;
        this.errores = errores;
    }

    public int getStatus() {
        return status;
    }

    public Map<String, Object> cuerpo(String instancia) {
        Map<String, Object> c = new LinkedHashMap<>();
        c.put("type", BASE + tipo);
        c.put("title", titulo);
        c.put("status", status);
        c.put("detail", getMessage());
        c.put("instance", instancia);
        if (errores != null && !errores.isEmpty()) {
            c.put("errores", errores);
        }
        c.put("message", getMessage());
        c.put("data", null);
        c.put("timestamp", Instant.now().toString());
        return c;
    }

    /** El mismo cuerpo escrito a mano, para el filtro de JWT (corre antes de Spring MVC). */
    public String json(String instancia) {
        String detalle = getMessage().replace('"', '\'');
        return "{\"type\":\"" + BASE + tipo + "\",\"title\":\"" + titulo + "\",\"status\":" + status
                + ",\"detail\":\"" + detalle + "\",\"instance\":\"" + instancia + "\",\"message\":\"" + detalle
                + "\",\"data\":null,\"timestamp\":\"" + Instant.now() + "\"}";
    }

    // ---- Los tipos de problema que usa este servicio (los mismos del contrato) ----

    public static Problema datosInvalidos(String detalle) {
        return new Problema(400, "datos-invalidos", "Datos inválidos", detalle);
    }

    public static Problema noAutenticado(String detalle) {
        return new Problema(401, "no-autenticado", "No autenticado", detalle);
    }

    public static Problema sinPermiso(String detalle) {
        return new Problema(403, "sin-permiso", "Sin permiso", detalle);
    }

    public static Problema solicitudNoEncontrada(Object id) {
        return new Problema(404, "solicitud-no-encontrada", "Solicitud no encontrada",
                "No existe la solicitud " + id + ".");
    }

    public static Problema periodoNoEncontrado(String periodo) {
        return new Problema(404, "periodo-no-encontrado", "Periodo no encontrado",
                "No existe el periodo " + periodo + ".");
    }

    public static Problema estadoNoPermitido(String detalle) {
        return new Problema(409, "estado-no-permitido", "Cambio de estado no permitido", detalle);
    }

    public static Problema errorInterno(String detalle) {
        return new Problema(500, "error-interno", "Error interno", detalle);
    }
}
