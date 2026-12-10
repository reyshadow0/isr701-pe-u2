package ec.edu.uteq.presus.notificaciones;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Aviso registrado cuando cambia un recurso (por ahora, una solicitud). */
@Entity
@Table(name = "notificaciones")
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String tipo;

    @Column(nullable = false)
    private String recursoId;

    @Column(length = 300)
    private String detalle;

    @Column(nullable = false, length = 60)
    private String usuario;

    @Column(nullable = false)
    private Instant fecha;

    protected Notificacion() {
        // lo pide JPA
    }

    public Notificacion(String tipo, String recursoId, String detalle, String usuario) {
        this.tipo = tipo;
        this.recursoId = recursoId;
        this.detalle = detalle;
        this.usuario = usuario;
        this.fecha = Instant.now();
    }

    public Long getId() { return id; }
    public String getTipo() { return tipo; }
    public String getRecursoId() { return recursoId; }
    public String getDetalle() { return detalle; }
    public String getUsuario() { return usuario; }
    public Instant getFecha() { return fecha; }
}
