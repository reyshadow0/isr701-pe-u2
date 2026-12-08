package ec.edu.uteq.presus.solicitudes;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** Cuerpos de entrada y salida, con los mismos nombres que los esquemas de docs/api/openapi.yaml. */
public final class Dtos {

    private Dtos() {
    }

    /** Esquema SolicitudNueva. */
    public record SolicitudNueva(
            @NotBlank(message = "es obligatorio")
            @Pattern(regexp = "^[A-Z]{3}-[0-9]{4}-[0-9]{4}$", message = "debe tener la forma SPA-2026-2027")
            String periodo,
            @NotBlank(message = "es obligatorio")
            @Size(min = 10, max = 300, message = "debe tener entre 10 y 300 caracteres")
            String tituloTrabajo,
            @Size(max = 120, message = "máximo 120 caracteres")
            String carrera) {
    }

    /** Esquema CambioEstado. */
    public record CambioEstado(
            @NotNull(message = "es obligatorio") EstadoSolicitud estado,
            @Size(max = 500, message = "máximo 500 caracteres") String motivo) {
    }

    /** Esquema Estudiante. */
    public record Estudiante(UUID id, String nombre, String correo) {
    }

    /** Esquema Solicitud. */
    public record SolicitudVista(UUID id, String periodo, String tituloTrabajo, String carrera,
                                 Estudiante estudiante, EstadoSolicitud estado, String tutor,
                                 int documentosEntregados, String fechaPredefensa, String creadaEn,
                                 String actualizadaEn) {

        static SolicitudVista de(Solicitud s) {
            return new SolicitudVista(s.getId(), s.getPeriodo(), s.getTituloTrabajo(), s.getCarrera(),
                    new Estudiante(s.getEstudianteId(), s.getEstudianteNombre(), s.getEstudianteCorreo()),
                    s.getEstado(), s.getTutor(), s.getDocumentosEntregados(),
                    s.getFechaPredefensa() == null ? null : s.getFechaPredefensa().toString(),
                    s.getCreadaEn().toString(), s.getActualizadaEn().toString());
        }
    }

    /** Esquema InfoPagina. */
    public record InfoPagina(int numero, int tamano, long totalElementos, int totalPaginas) {
    }

    /** Esquema PaginaSolicitudes. */
    public record PaginaSolicitudes(List<SolicitudVista> contenido, InfoPagina pagina) {
    }
}
