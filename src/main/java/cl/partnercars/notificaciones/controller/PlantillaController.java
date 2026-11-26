package cl.partnercars.notificaciones.controller;

import cl.partnercars.notificaciones.model.PlantillaNotificacion;
import cl.partnercars.notificaciones.service.PlantillaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@Log4j2
@RestController
@RequestMapping("/plantillas")
@RequiredArgsConstructor
public class PlantillaController {

    private final PlantillaService plantillaService;

    @GetMapping
    public ResponseEntity<List<PlantillaNotificacion>> listar() {
        log.debug("GET /plantillas");
        return ResponseEntity.ok(plantillaService.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PlantillaNotificacion> obtener(@PathVariable Long id) {
        log.debug("GET /plantillas/{}", id);
        return ResponseEntity.ok(plantillaService.obtener(id));
    }

    @PostMapping
    public ResponseEntity<PlantillaNotificacion> crear(@Valid @RequestBody PlantillaNotificacion plantilla) {
        log.debug("POST /plantillas con código {}", plantilla.getCodigo());
        PlantillaNotificacion creada = plantillaService.crear(plantilla);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creada.getId())
                .toUri();
        return ResponseEntity.created(ubicacion).body(creada);
    }

    @PutMapping("/{id}")
    public ResponseEntity<PlantillaNotificacion> actualizar(@PathVariable Long id,
                                                            @Valid @RequestBody PlantillaNotificacion plantilla) {
        log.debug("PUT /plantillas/{}", id);
        return ResponseEntity.ok(plantillaService.actualizar(id, plantilla));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        log.debug("DELETE /plantillas/{}", id);
        plantillaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
