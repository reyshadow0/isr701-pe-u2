package ec.edu.uteq.presus.solicitudes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Solicitud de pre-sustentación (esquema Solicitud del contrato). Vive solo en la base de este servicio. */
@Entity
@Table(name = "solicitudes")
public class Solicitud {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 13)
    private String periodo;

    @Column(nullable = false, length = 300)
    private String tituloTrabajo;

    @Column(length = 120)
    private String carrera;

    // Copia de los datos del estudiante que vienen en el JWT: este servicio no lee la base de usuarios.
    @Column(nullable = false)
    private UUID estudianteId;

    @Column(nullable = false, length = 120)
    private String estudianteNombre;

    @Column(nullable = false, length = 120)
    private String estudianteCorreo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private EstadoSolicitud estado;

    // Copias de datos de Cronograma (otro servicio). En esta práctica quedan en null.
    private String tutor;

    private LocalDate fechaPredefensa;

    @Column(nullable = false)
    private int documentosEntregados;

    @Column(nullable = false)
    private Instant creadaEn;

    @Column(nullable = false)
    private Instant actualizadaEn;

    // Idempotency-Key del POST: si llega repetida, se devuelve esta misma solicitud con 200.
    private UUID claveIdempotencia;

    protected Solicitud() {
        // lo pide JPA
    }

    public Solicitud(String periodo, String tituloTrabajo, String carrera, UsuarioToken estudiante,
                     UUID claveIdempotencia) {
        this.periodo = periodo;
        this.tituloTrabajo = tituloTrabajo;
        this.carrera = carrera;
        this.estudianteId = estudiante.id();
        this.estudianteNombre = estudiante.nombre();
        this.estudianteCorreo = estudiante.correo();
        this.estado = EstadoSolicitud.REGISTRADA;
        this.documentosEntregados = 0;
        this.creadaEn = Instant.now();
        this.actualizadaEn = this.creadaEn;
        this.claveIdempotencia = claveIdempotencia;
    }

    public void cambiarEstado(EstadoSolicitud nuevo) {
        this.estado = nuevo;
        this.actualizadaEn = Instant.now();
    }

    public UUID getId() { return id; }
    public String getPeriodo() { return periodo; }
    public String getTituloTrabajo() { return tituloTrabajo; }
    public String getCarrera() { return carrera; }
    public UUID getEstudianteId() { return estudianteId; }
    public String getEstudianteNombre() { return estudianteNombre; }
    public String getEstudianteCorreo() { return estudianteCorreo; }
    public EstadoSolicitud getEstado() { return estado; }
    public String getTutor() { return tutor; }
    public LocalDate getFechaPredefensa() { return fechaPredefensa; }
    public int getDocumentosEntregados() { return documentosEntregados; }
    public Instant getCreadaEn() { return creadaEn; }
    public Instant getActualizadaEn() { return actualizadaEn; }
}
