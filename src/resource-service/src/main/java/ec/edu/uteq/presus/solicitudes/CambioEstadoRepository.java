package ec.edu.uteq.presus.solicitudes;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CambioEstadoRepository extends JpaRepository<CambioEstadoRegistro, UUID> {
}
