package cl.partnercars.notificaciones.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Entity
@Table(name = "plantillas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class PlantillaNotificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_plantilla")
    @EqualsAndHashCode.Include
    private Long id;

    @NotBlank(message = "El código de la plantilla es obligatorio")
    @Size(max = 50, message = "El código no puede superar los 50 caracteres")
    @Pattern(regexp = "^[A-Z][A-Z0-9_]*$",
            message = "El código va en mayúsculas y con guiones bajos, por ejemplo SOLICITUD_EVALUADA")
    @Column(name = "codigo", nullable = false, unique = true, length = 50)
    private String codigo;

    @NotBlank(message = "El asunto es obligatorio")
    @Size(max = 150, message = "El asunto no puede superar los 150 caracteres")
    @Column(name = "asunto", nullable = false, length = 150)
    private String asunto;

    @NotBlank(message = "El cuerpo es obligatorio")
    @Size(max = 2000, message = "El cuerpo no puede superar los 2000 caracteres")
    @Column(name = "cuerpo", nullable = false, length = 2000)
    private String cuerpo;

    @Column(name = "activa", nullable = false)
    private Boolean activa;

    @JsonIgnore
    @OneToMany(mappedBy = "plantilla")
    private List<Notificacion> notificaciones;

    @PrePersist
    void alCrear() {
        if (activa == null) {
            activa = true;
        }
    }
}
