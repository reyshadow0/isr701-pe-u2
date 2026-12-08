package ec.edu.uteq.presus.solicitudes;

import ec.edu.uteq.presus.solicitudes.Dtos.CambioEstado;
import ec.edu.uteq.presus.solicitudes.Dtos.InfoPagina;
import ec.edu.uteq.presus.solicitudes.Dtos.PaginaSolicitudes;
import ec.edu.uteq.presus.solicitudes.Dtos.SolicitudNueva;
import ec.edu.uteq.presus.solicitudes.Dtos.SolicitudVista;
import jakarta.persistence.criteria.Predicate;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Las operaciones de /solicitudes del contrato docs/api/openapi.yaml (FORM-TL-03), con las mismas rutas,
 * esquemas y códigos: crearSolicitud, listarSolicitudes, obtenerSolicitud y cambiarEstadoSolicitud.
 * Por el gateway llevan el prefijo /api/v1.
 */
@RestController
@RequestMapping("/api/v1/solicitudes")
public class SolicitudController {

    private static final String PATRON_PERIODO = "^[A-Z]{3}-[0-9]{4}-[0-9]{4}$";

    private final SolicitudRepository repositorio;
    private final CambioEstadoRepository historial;
    private final ClienteNotificaciones notificaciones;
    private final Set<String> periodos;

    public SolicitudController(SolicitudRepository repositorio, CambioEstadoRepository historial,
                               ClienteNotificaciones notificaciones,
                               @Value("${app.periodos}") Set<String> periodos) {
        this.repositorio = repositorio;
        this.historial = historial;
        this.notificaciones = notificaciones;
        this.periodos = periodos;
    }

    /** crearSolicitud (HU-01). Rol: estudiante. El estudiante sale del JWT, no del cuerpo. */
    @PostMapping
    public ResponseEntity<SolicitudVista> crear(
            @RequestHeader(value = "Idempotency-Key", required = false) UUID claveIdempotencia,
            @Valid @RequestBody SolicitudNueva nueva, HttpServletRequest peticion) {
        UsuarioToken usuario = usuario(peticion);
        if (!usuario.esEstudiante()) {
            throw Problema.sinPermiso("Esta operación requiere el rol de estudiante.");
        }
        validarPeriodo(nueva.periodo());
        if (claveIdempotencia != null) {
            Optional<Solicitud> repetida =
                    repositorio.findByEstudianteIdAndClaveIdempotencia(usuario.id(), claveIdempotencia);
            if (repetida.isPresent()) {
                return ResponseEntity.ok(SolicitudVista.de(repetida.get()));
            }
        }
        Solicitud guardada = repositorio.save(new Solicitud(nueva.periodo(), nueva.tituloTrabajo(),
                nueva.carrera(), usuario, claveIdempotencia));
        notificaciones.avisar("SOLICITUD_CREADA", guardada.getId(), guardada.getTituloTrabajo(),
                peticion.getHeader("Authorization"));
        return ResponseEntity.created(URI.create("/api/v1/solicitudes/" + guardada.getId()))
                .body(SolicitudVista.de(guardada));
    }

    /**
     * listarSolicitudes (HU-04 y HU-05). El coordinador ve todas; cualquier otro rol, solo las suyas
     * (filtro por el sub del JWT). Filtros opcionales: periodo y estado. Paginado: pagina desde 0, tamano 1-50.
     */
    @GetMapping
    public PaginaSolicitudes listar(@RequestParam(required = false) String periodo,
                                    @RequestParam(required = false) EstadoSolicitud estado,
                                    @RequestParam(defaultValue = "0") int pagina,
                                    @RequestParam(defaultValue = "10") int tamano,
                                    HttpServletRequest peticion) {
        if (pagina < 0) {
            throw Problema.datosInvalidos("El parámetro pagina debe ser 0 o mayor.");
        }
        if (tamano < 1 || tamano > 50) {
            throw Problema.datosInvalidos("El parámetro tamano debe estar entre 1 y 50.");
        }
        if (periodo != null) {
            validarPeriodo(periodo);
        }
        UsuarioToken usuario = usuario(peticion);
        Specification<Solicitud> filtro = (raiz, consulta, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (periodo != null) {
                condiciones.add(cb.equal(raiz.get("periodo"), periodo));
            }
            if (estado != null) {
                condiciones.add(cb.equal(raiz.get("estado"), estado));
            }
            if (!usuario.esCoordinador()) {
                condiciones.add(cb.equal(raiz.get("estudianteId"), usuario.id()));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
        Page<Solicitud> resultado = repositorio.findAll(filtro,
                PageRequest.of(pagina, tamano, Sort.by("creadaEn")));
        return new PaginaSolicitudes(resultado.map(SolicitudVista::de).getContent(),
                new InfoPagina(pagina, tamano, resultado.getTotalElements(), resultado.getTotalPages()));
    }

    /** obtenerSolicitud (HU-04). Si es de otro estudiante responde 404, no 403, para no confirmar que existe. */
    @GetMapping("/{idSolicitud}")
    public SolicitudVista obtener(@PathVariable UUID idSolicitud, HttpServletRequest peticion) {
        Solicitud solicitud = repositorio.findById(idSolicitud)
                .orElseThrow(() -> Problema.solicitudNoEncontrada(idSolicitud));
        UsuarioToken usuario = usuario(peticion);
        if (!usuario.esCoordinador() && !solicitud.getEstudianteId().equals(usuario.id())) {
            throw Problema.solicitudNoEncontrada(idSolicitud);
        }
        return SolicitudVista.de(solicitud);
    }

    /**
     * cambiarEstadoSolicitud. Rol: coordinador. Solo cambia el estado. No deja pasar a LISTA_PARA_PREDEFENSA
     * sin reporte de similitud (HU-03): como este servicio todavía no registra reportes, ese cambio
     * siempre responde 409.
     */
    @PatchMapping("/{idSolicitud}")
    @Transactional
    public SolicitudVista cambiarEstado(@PathVariable UUID idSolicitud, @Valid @RequestBody CambioEstado cambio,
                                        HttpServletRequest peticion) {
        UsuarioToken usuario = usuario(peticion);
        if (!usuario.esCoordinador()) {
            throw Problema.sinPermiso("Esta operación requiere el rol de coordinador de titulación.");
        }
        Solicitud solicitud = repositorio.findById(idSolicitud)
                .orElseThrow(() -> Problema.solicitudNoEncontrada(idSolicitud));
        EstadoSolicitud anterior = solicitud.getEstado();
        if (cambio.estado() == EstadoSolicitud.LISTA_PARA_PREDEFENSA) {
            throw Problema.estadoNoPermitido(
                    "La solicitud no puede pasar a LISTA_PARA_PREDEFENSA sin reporte de similitud.");
        }
        if (!anterior.puedePasarA(cambio.estado())) {
            throw Problema.estadoNoPermitido(
                    "La solicitud no puede pasar de " + anterior + " a " + cambio.estado() + ".");
        }
        solicitud.cambiarEstado(cambio.estado());
        repositorio.save(solicitud);
        historial.save(new CambioEstadoRegistro(idSolicitud, anterior, cambio.estado(), cambio.motivo(),
                usuario.id()));
        notificaciones.avisar("ESTADO_CAMBIADO", idSolicitud, anterior + " -> " + cambio.estado(),
                peticion.getHeader("Authorization"));
        return SolicitudVista.de(solicitud);
    }

    private void validarPeriodo(String periodo) {
        if (!periodo.matches(PATRON_PERIODO)) {
            throw Problema.datosInvalidos("El periodo debe tener la forma SPA-2026-2027.");
        }
        if (!periodos.contains(periodo)) {
            throw Problema.periodoNoEncontrado(periodo);
        }
    }

    private static UsuarioToken usuario(HttpServletRequest peticion) {
        return (UsuarioToken) peticion.getAttribute(FiltroJwt.USUARIO);
    }
}
