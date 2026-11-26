package cl.partnercars.notificaciones.service;

import cl.partnercars.notificaciones.exception.ConflictoException;
import cl.partnercars.notificaciones.exception.RecursoNoEncontradoException;
import cl.partnercars.notificaciones.model.PlantillaNotificacion;
import cl.partnercars.notificaciones.repository.NotificacionRepository;
import cl.partnercars.notificaciones.repository.PlantillaNotificacionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Log4j2
@Service
@RequiredArgsConstructor
public class PlantillaService {

    private final PlantillaNotificacionRepository plantillaRepository;
    private final NotificacionRepository notificacionRepository;

    @Transactional(readOnly = true)
    public List<PlantillaNotificacion> listar() {
        return plantillaRepository.findAll(Sort.by("codigo"));
    }

    @Transactional(readOnly = true)
    public PlantillaNotificacion obtener(Long id) {
        return plantillaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la plantilla con id " + id));
    }

    @Transactional(readOnly = true)
    public PlantillaNotificacion obtenerPorCodigo(String codigo) {
        return plantillaRepository.findByCodigo(codigo)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la plantilla " + codigo));
    }

    @Transactional
    public PlantillaNotificacion crear(PlantillaNotificacion plantilla) {
        if (plantillaRepository.existsByCodigo(plantilla.getCodigo())) {
            throw new ConflictoException("Ya existe la plantilla " + plantilla.getCodigo());
        }
        plantilla.setId(null);
        PlantillaNotificacion creada = plantillaRepository.save(plantilla);
        log.info("Plantilla creada: {} (id {}, activa: {})", creada.getCodigo(), creada.getId(), creada.getActiva());
        return creada;
    }

    @Transactional
    public PlantillaNotificacion actualizar(Long id, PlantillaNotificacion datos) {
        PlantillaNotificacion plantilla = obtener(id);
        if (plantillaRepository.existsByCodigoAndIdNot(datos.getCodigo(), id)) {
            throw new ConflictoException("Ya existe otra plantilla con el código " + datos.getCodigo());
        }
        plantilla.setCodigo(datos.getCodigo());
        plantilla.setAsunto(datos.getAsunto());
        plantilla.setCuerpo(datos.getCuerpo());
        if (datos.getActiva() != null) {
            plantilla.setActiva(datos.getActiva());
        }
        PlantillaNotificacion actualizada = plantillaRepository.save(plantilla);
        log.info("Plantilla actualizada: {} (id {}, activa: {})", actualizada.getCodigo(), id, actualizada.getActiva());
        return actualizada;
    }

    @Transactional
    public void eliminar(Long id) {
        PlantillaNotificacion plantilla = obtener(id);
        if (notificacionRepository.existsByPlantillaId(id)) {
            throw new ConflictoException("No se puede eliminar la plantilla " + plantilla.getCodigo()
                    + " porque tiene notificaciones asociadas; desactívala en su lugar");
        }
        plantillaRepository.delete(plantilla);
        log.info("Plantilla eliminada: {} (id {})", plantilla.getCodigo(), id);
    }
}
