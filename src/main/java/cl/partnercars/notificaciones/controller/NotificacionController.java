package cl.partnercars.notificaciones.controller;

import cl.partnercars.notificaciones.dto.NotificacionRequest;
import cl.partnercars.notificaciones.model.EstadoNotificacion;
import cl.partnercars.notificaciones.model.Notificacion;
import cl.partnercars.notificaciones.service.NotificacionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@Log4j2
@RestController
@RequestMapping("/notificaciones")
@RequiredArgsConstructor
public class NotificacionController {

    private final NotificacionService notificacionService;

    @GetMapping
    public ResponseEntity<List<Notificacion>> listar(@RequestParam(required = false) EstadoNotificacion estado,
                                                     @RequestParam(required = false) String destinatario) {
        log.debug("GET /notificaciones con estado={} y destinatario={}", estado, destinatario);
        return ResponseEntity.ok(notificacionService.listar(estado, destinatario));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Notificacion> obtener(@PathVariable Long id) {
        log.debug("GET /notificaciones/{}", id);
        return ResponseEntity.ok(notificacionService.obtener(id));
    }

    @PostMapping
    public ResponseEntity<Notificacion> crear(@Valid @RequestBody NotificacionRequest request) {
        log.debug("POST /notificaciones con la plantilla {} para {}", request.getCodigoPlantilla(), request.getDestinatario());
        Notificacion creada = notificacionService.crear(request);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creada.getId())
                .toUri();
        return ResponseEntity.created(ubicacion).body(creada);
    }

    @PostMapping("/{id}/reintento")
    public ResponseEntity<Notificacion> reintentar(@PathVariable Long id) {
        log.debug("POST /notificaciones/{}/reintento", id);
        return ResponseEntity.ok(notificacionService.reintentar(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        log.debug("DELETE /notificaciones/{}", id);
        notificacionService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
