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
import java.util.UUID;

/** Historial de cambios de estado: el contrato dice que el «motivo» queda en el historial. */
@Entity
@Table(name = "historial_estados")
public class CambioEstadoRegistro {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID solicitudId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private EstadoSolicitud desde;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private EstadoSolicitud hacia;

    @Column(length = 500)
    private String motivo;

    @Column(nullable = false)
    private UUID coordinadorId;

    @Column(nullable = false)
    private Instant fecha;

    protected CambioEstadoRegistro() {
        // lo pide JPA
    }

    public CambioEstadoRegistro(UUID solicitudId, EstadoSolicitud desde, EstadoSolicitud hacia, String motivo,
                                UUID coordinadorId) {
        this.solicitudId = solicitudId;
        this.desde = desde;
        this.hacia = hacia;
        this.motivo = motivo;
        this.coordinadorId = coordinadorId;
        this.fecha = Instant.now();
    }
}
