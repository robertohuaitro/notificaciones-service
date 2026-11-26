package cl.partnercars.notificaciones.service;

import cl.partnercars.notificaciones.dto.NotificacionRequest;
import cl.partnercars.notificaciones.exception.ConflictoException;
import cl.partnercars.notificaciones.exception.RecursoNoEncontradoException;
import cl.partnercars.notificaciones.exception.SolicitudInvalidaException;
import cl.partnercars.notificaciones.model.EstadoNotificacion;
import cl.partnercars.notificaciones.model.Notificacion;
import cl.partnercars.notificaciones.model.PlantillaNotificacion;
import cl.partnercars.notificaciones.repository.NotificacionRepository;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Log4j2
@Service
public class NotificacionService {

    private static final int LARGO_MAXIMO_ASUNTO = 200;
    private static final int LARGO_MAXIMO_CUERPO = 4000;
    private static final int LARGO_MAXIMO_DETALLE_ERROR = 500;

    private final NotificacionRepository notificacionRepository;
    private final PlantillaService plantillaService;
    private final RenderizadorPlantillas renderizador;
    private final CorreoService correoService;
    private final int maximoIntentos;

    public NotificacionService(NotificacionRepository notificacionRepository,
                               PlantillaService plantillaService,
                               RenderizadorPlantillas renderizador,
                               CorreoService correoService,
                               @Value("${app.notificaciones.max-intentos}") int maximoIntentos) {
        this.notificacionRepository = notificacionRepository;
        this.plantillaService = plantillaService;
        this.renderizador = renderizador;
        this.correoService = correoService;
        this.maximoIntentos = maximoIntentos;
    }

    @Transactional(readOnly = true)
    public List<Notificacion> listar(EstadoNotificacion estado, String destinatario) {
        if (destinatario != null && estado != null) {
            return notificacionRepository.findByDestinatarioIgnoreCaseAndEstadoOrderByIdAsc(destinatario, estado);
        }
        if (destinatario != null) {
            return notificacionRepository.findByDestinatarioIgnoreCaseOrderByIdAsc(destinatario);
        }
        if (estado != null) {
            return notificacionRepository.findByEstadoOrderByIdAsc(estado);
        }
        return notificacionRepository.findAllByOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public Notificacion obtener(Long id) {
        return notificacionRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la notificación con id " + id));
    }

    @Transactional
    public Notificacion crear(NotificacionRequest request) {
        PlantillaNotificacion plantilla = plantillaService.obtenerPorCodigo(request.getCodigoPlantilla());
        if (!Boolean.TRUE.equals(plantilla.getActiva())) {
            throw new ConflictoException("La plantilla " + plantilla.getCodigo() + " está desactivada");
        }

        Map<String, String> variables = request.getVariables() != null ? request.getVariables() : Map.of();
        List<String> faltantes = renderizador.variablesFaltantes(variables, plantilla.getAsunto(), plantilla.getCuerpo());
        if (!faltantes.isEmpty()) {
            throw new SolicitudInvalidaException("Faltan variables para la plantilla " + plantilla.getCodigo()
                    + ": " + String.join(", ", faltantes));
        }
        String asunto = renderizador.renderizar(plantilla.getAsunto(), variables);
        String cuerpo = renderizador.renderizar(plantilla.getCuerpo(), variables);
        validarLargo("asunto", asunto, LARGO_MAXIMO_ASUNTO);
        validarLargo("cuerpo", cuerpo, LARGO_MAXIMO_CUERPO);

        Notificacion notificacion = notificacionRepository.save(Notificacion.builder()
                .plantilla(plantilla)
                .destinatario(request.getDestinatario())
                .asunto(asunto)
                .cuerpo(cuerpo)
                .referencia(request.getReferencia())
                .estado(EstadoNotificacion.PENDIENTE)
                .intentos(0)
                .build());
        intentarEnvio(notificacion);
        return notificacionRepository.save(notificacion);
    }

    @Transactional
    public Notificacion reintentar(Long id) {
        Notificacion notificacion = obtener(id);
        if (!notificacion.getEstado().puedeCambiarA(EstadoNotificacion.ENVIADA)) {
            throw new ConflictoException("La notificación " + id + " ya fue enviada; solo se reintenta una notificación FALLIDA");
        }
        if (notificacion.getIntentos() >= maximoIntentos) {
            throw new ConflictoException("La notificación " + id + " ya alcanzó el máximo de "
                    + maximoIntentos + " intentos");
        }
        intentarEnvio(notificacion);
        return notificacionRepository.save(notificacion);
    }

    @Transactional
    public void eliminar(Long id) {
        Notificacion notificacion = obtener(id);
        notificacionRepository.delete(notificacion);
        log.info("Notificación {} eliminada (estaba {})", id, notificacion.getEstado());
    }

    private void intentarEnvio(Notificacion notificacion) {
        notificacion.setIntentos(notificacion.getIntentos() + 1);
        try {
            correoService.enviar(notificacion.getDestinatario(), notificacion.getAsunto(), notificacion.getCuerpo());
            notificacion.setEstado(EstadoNotificacion.ENVIADA);
            notificacion.setFechaEnvio(LocalDateTime.now());
            notificacion.setDetalleError(null);
            log.info("Notificación {} enviada a {} con la plantilla {} (intento {})", notificacion.getId(),
                    notificacion.getDestinatario(), notificacion.getPlantilla().getCodigo(), notificacion.getIntentos());
        } catch (MailException e) {
            notificacion.setEstado(EstadoNotificacion.FALLIDA);
            notificacion.setDetalleError(resumirError(e.getMessage()));
            log.warn("No se pudo enviar la notificación {} a {} (intento {} de {}): {}", notificacion.getId(),
                    notificacion.getDestinatario(), notificacion.getIntentos(), maximoIntentos, e.getMessage());
        }
    }

    private void validarLargo(String campo, String valor, int largoMaximo) {
        if (valor.length() > largoMaximo) {
            throw new SolicitudInvalidaException("El " + campo + " del correo supera los " + largoMaximo
                    + " caracteres con las variables reemplazadas");
        }
    }

    private String resumirError(String mensaje) {
        if (mensaje == null) {
            return "El servidor de correo rechazó el envío sin dar detalles";
        }
        String enUnaLinea = mensaje.replaceAll("\\s+", " ").trim();
        return enUnaLinea.length() <= LARGO_MAXIMO_DETALLE_ERROR
                ? enUnaLinea
                : enUnaLinea.substring(0, LARGO_MAXIMO_DETALLE_ERROR);
    }
}
