package cl.partnercars.notificaciones.repository;

import cl.partnercars.notificaciones.model.EstadoNotificacion;
import cl.partnercars.notificaciones.model.Notificacion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {

    @EntityGraph(attributePaths = "plantilla")
    List<Notificacion> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = "plantilla")
    List<Notificacion> findByEstadoOrderByIdAsc(EstadoNotificacion estado);

    @EntityGraph(attributePaths = "plantilla")
    List<Notificacion> findByDestinatarioIgnoreCaseOrderByIdAsc(String destinatario);

    @EntityGraph(attributePaths = "plantilla")
    List<Notificacion> findByDestinatarioIgnoreCaseAndEstadoOrderByIdAsc(String destinatario, EstadoNotificacion estado);

    boolean existsByPlantillaId(Long plantillaId);
}
