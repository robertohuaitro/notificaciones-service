package cl.partnercars.notificaciones.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificacionRequest {

    @NotBlank(message = "El código de la plantilla es obligatorio")
    private String codigoPlantilla;

    @NotBlank(message = "El destinatario es obligatorio")
    @Email(message = "El destinatario no tiene un formato de email válido")
    @Size(max = 120, message = "El destinatario no puede superar los 120 caracteres")
    private String destinatario;

    private Map<String, String> variables;

    @Size(max = 100, message = "La referencia no puede superar los 100 caracteres")
    private String referencia;
}
