package ec.edu.uteq.presus.notificaciones;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {

    List<Notificacion> findByRecursoIdOrderByIdAsc(String recursoId);

    List<Notificacion> findTop50ByOrderByIdDesc();
}
