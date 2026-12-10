package ec.edu.uteq.presus.notificaciones;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** POST /api/notifications (lo llama resource-service) y GET para verificar el flujo 3. */
@RestController
@RequestMapping("/api/notifications")
public class NotificacionController {

    public record NotificacionNueva(
            @NotBlank(message = "no puede estar vacío") @Size(max = 40, message = "máximo 40 caracteres") String tipo,
            @NotBlank(message = "es obligatorio") @Size(max = 60, message = "máximo 60 caracteres") String recursoId,
            @Size(max = 300, message = "máximo 300 caracteres") String detalle) {
    }

    public record NotificacionVista(Long id, String tipo, String recursoId, String detalle, String usuario,
                                    String fecha) {

        static NotificacionVista de(Notificacion n) {
            return new NotificacionVista(n.getId(), n.getTipo(), n.getRecursoId(), n.getDetalle(), n.getUsuario(),
                    n.getFecha().toString());
        }
    }

    private final NotificacionRepository repositorio;

    public NotificacionController(NotificacionRepository repositorio) {
        this.repositorio = repositorio;
    }

    @PostMapping
    public ResponseEntity<Respuesta<NotificacionVista>> registrar(@Valid @RequestBody NotificacionNueva nueva,
                                                                  HttpServletRequest peticion) {
        String usuario = (String) peticion.getAttribute(FiltroJwt.USUARIO);
        Notificacion guardada = repositorio.save(
                new Notificacion(nueva.tipo(), nueva.recursoId(), nueva.detalle(), usuario));
        return ResponseEntity.status(201)
                .body(Respuesta.de(201, NotificacionVista.de(guardada), "Notificación registrada"));
    }

    /** Con ?recursoId= devuelve las de ese recurso; sin él, las últimas 50. */
    @GetMapping
    public Respuesta<List<NotificacionVista>> listar(@RequestParam(required = false) String recursoId) {
        List<Notificacion> lista = recursoId != null
                ? repositorio.findByRecursoIdOrderByIdAsc(recursoId)
                : repositorio.findTop50ByOrderByIdDesc();
        return Respuesta.de(200, lista.stream().map(NotificacionVista::de).toList(), "Notificaciones");
    }
}
