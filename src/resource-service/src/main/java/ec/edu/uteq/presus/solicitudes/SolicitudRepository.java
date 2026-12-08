package ec.edu.uteq.presus.solicitudes;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SolicitudRepository extends JpaRepository<Solicitud, UUID>, JpaSpecificationExecutor<Solicitud> {

    Optional<Solicitud> findByEstudianteIdAndClaveIdempotencia(UUID estudianteId, UUID claveIdempotencia);
}
