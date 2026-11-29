package cl.partnercars.notificaciones;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class NotificacionesServiceApplicationTests {

    private static final String AUTHORIZATION = "Authorization";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private JavaMailSender javaMailSender;

    @Test
    void listarPlantillasSinTokenResponde401() throws Exception {
        mockMvc.perform(get("/plantillas"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listarNotificacionesConRolUserResponde403() throws Exception {
        mockMvc.perform(get("/notificaciones").header(AUTHORIZATION, TokenPruebas.usuario()))
                .andExpect(status().isForbidden());
    }

    @Test
    void crudCompletoDePlantilla() throws Exception {
        long id = crearPlantilla("PRUEBA_CRUD");

        mockMvc.perform(get("/plantillas/" + id).header(AUTHORIZATION, TokenPruebas.admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("PRUEBA_CRUD"))
                .andExpect(jsonPath("$.activa").value(true));

        mockMvc.perform(put("/plantillas/" + id)
                        .header(AUTHORIZATION, TokenPruebas.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"PRUEBA_CRUD\",\"asunto\":\"Asunto nuevo\",\"cuerpo\":\"Cuerpo nuevo\",\"activa\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.asunto").value("Asunto nuevo"))
                .andExpect(jsonPath("$.activa").value(false));

        mockMvc.perform(delete("/plantillas/" + id).header(AUTHORIZATION, TokenPruebas.admin()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/plantillas/" + id).header(AUTHORIZATION, TokenPruebas.admin()))
                .andExpect(status().isNotFound());
    }

    @Test
    void crearPlantillaConCodigoDuplicadoResponde409() throws Exception {
        crearPlantilla("PRUEBA_DUPLICADA");
        mockMvc.perform(post("/plantillas")
                        .header(AUTHORIZATION, TokenPruebas.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoPlantilla("PRUEBA_DUPLICADA")))
                .andExpect(status().isConflict());
    }

    @Test
    void crearPlantillaInvalidaResponde400ConDetalle() throws Exception {
        mockMvc.perform(post("/plantillas")
                        .header(AUTHORIZATION, TokenPruebas.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"en minusculas\",\"asunto\":\"\",\"cuerpo\":\"Hola\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.codigo").exists())
                .andExpect(jsonPath("$.detalles.asunto").exists());
    }

    @Test
    void enviarNotificacionArmaElCorreoYQuedaEnviada() throws Exception {
        crearPlantilla("PRUEBA_ENVIO");

        enviarNotificacion("PRUEBA_ENVIO", "ana@mail.cl")
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.estado").value("ENVIADA"))
                .andExpect(jsonPath("$.intentos").value(1))
                .andExpect(jsonPath("$.asunto").value("Tu solicitud 15 fue evaluada"))
                .andExpect(jsonPath("$.cuerpo").value("Hola Ana, tu solicitud 15 quedó EN_EVALUACION."))
                .andExpect(jsonPath("$.plantilla.codigo").value("PRUEBA_ENVIO"));

        ArgumentCaptor<SimpleMailMessage> correo = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(javaMailSender).send(correo.capture());
        assertThat(correo.getValue().getTo()).containsExactly("ana@mail.cl");
        assertThat(correo.getValue().getFrom()).isEqualTo("notificaciones@test.cl");
        assertThat(correo.getValue().getSubject()).isEqualTo("Tu solicitud 15 fue evaluada");
    }

    @Test
    void notificacionConVariablesFaltantesResponde400() throws Exception {
        crearPlantilla("PRUEBA_VARIABLES");

        mockMvc.perform(post("/notificaciones")
                        .header(AUTHORIZATION, TokenPruebas.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigoPlantilla\":\"PRUEBA_VARIABLES\",\"destinatario\":\"ana@mail.cl\","
                                + "\"variables\":{\"nombreCliente\":\"Ana\"}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Faltan variables para la plantilla PRUEBA_VARIABLES: idSolicitud, estado"));
        verifyNoInteractions(javaMailSender);
    }

    @Test
    void notificacionConPlantillaDesactivadaResponde409() throws Exception {
        long id = crearPlantilla("PRUEBA_DESACTIVADA");
        mockMvc.perform(put("/plantillas/" + id)
                        .header(AUTHORIZATION, TokenPruebas.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoPlantilla("PRUEBA_DESACTIVADA", false)))
                .andExpect(status().isOk());

        enviarNotificacion("PRUEBA_DESACTIVADA", "ana@mail.cl")
                .andExpect(status().isConflict());
        verifyNoInteractions(javaMailSender);
    }

    @Test
    void caidaDelSmtpDejaLaNotificacionFallidaYElReintentoLaEnvia() throws Exception {
        crearPlantilla("PRUEBA_FALLA");
        doThrow(new MailSendException("Couldn't connect to host, port: localhost, 1025;\n  nested exception is:\n\tjava.net.ConnectException: Connection refused"))
                .when(javaMailSender).send(any(SimpleMailMessage.class));

        long id = idDe(enviarNotificacion("PRUEBA_FALLA", "luis@mail.cl")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("FALLIDA"))
                .andExpect(jsonPath("$.intentos").value(1))
                .andExpect(jsonPath("$.detalleError").value("Couldn't connect to host, port: localhost, 1025; "
                        + "nested exception is: java.net.ConnectException: Connection refused")));

        doNothing().when(javaMailSender).send(any(SimpleMailMessage.class));
        reintentar(id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENVIADA"))
                .andExpect(jsonPath("$.intentos").value(2))
                .andExpect(jsonPath("$.detalleError").value(nullValue()));
    }

    @Test
    void noSeReintentaMasAllaDelMaximoDeIntentos() throws Exception {
        crearPlantilla("PRUEBA_MAXIMO");
        doThrow(new MailSendException("SMTP caído")).when(javaMailSender).send(any(SimpleMailMessage.class));

        long id = idDe(enviarNotificacion("PRUEBA_MAXIMO", "luis@mail.cl").andExpect(status().isCreated()));
        reintentar(id).andExpect(status().isOk()).andExpect(jsonPath("$.intentos").value(2));
        reintentar(id).andExpect(status().isOk()).andExpect(jsonPath("$.intentos").value(3));
        reintentar(id)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("La notificación " + id + " ya alcanzó el máximo de 3 intentos"));
    }

    @Test
    void reintentarUnaNotificacionEnviadaResponde409() throws Exception {
        crearPlantilla("PRUEBA_REINTENTO");
        long id = idDe(enviarNotificacion("PRUEBA_REINTENTO", "ana@mail.cl").andExpect(status().isCreated()));

        reintentar(id).andExpect(status().isConflict());
    }

    @Test
    void eliminarPlantillaConNotificacionesResponde409() throws Exception {
        long idPlantilla = crearPlantilla("PRUEBA_ELIMINAR");
        enviarNotificacion("PRUEBA_ELIMINAR", "ana@mail.cl").andExpect(status().isCreated());

        mockMvc.perform(delete("/plantillas/" + idPlantilla).header(AUTHORIZATION, TokenPruebas.admin()))
                .andExpect(status().isConflict());
    }

    private long crearPlantilla(String codigo) throws Exception {
        return idDe(mockMvc.perform(post("/plantillas")
                        .header(AUTHORIZATION, TokenPruebas.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoPlantilla(codigo)))
                .andExpect(status().isCreated()));
    }

    private String cuerpoPlantilla(String codigo) {
        return cuerpoPlantilla(codigo, true);
    }

    private String cuerpoPlantilla(String codigo, boolean activa) {
        return "{\"codigo\":\"" + codigo + "\",\"asunto\":\"Tu solicitud {{idSolicitud}} fue evaluada\","
                + "\"cuerpo\":\"Hola {{nombreCliente}}, tu solicitud {{idSolicitud}} quedó {{estado}}.\","
                + "\"activa\":" + activa + "}";
    }

    private ResultActions enviarNotificacion(String codigoPlantilla, String destinatario) throws Exception {
        return mockMvc.perform(post("/notificaciones")
                .header(AUTHORIZATION, TokenPruebas.admin())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"codigoPlantilla\":\"" + codigoPlantilla + "\",\"destinatario\":\"" + destinatario + "\","
                        + "\"variables\":{\"nombreCliente\":\"Ana\",\"idSolicitud\":\"15\",\"estado\":\"EN_EVALUACION\"},"
                        + "\"referencia\":\"solicitud:15\"}"));
    }

    private ResultActions reintentar(long id) throws Exception {
        return mockMvc.perform(post("/notificaciones/" + id + "/reintento").header(AUTHORIZATION, TokenPruebas.admin()));
    }

    private long idDe(ResultActions resultado) throws Exception {
        String respuesta = resultado.andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).get("id").asLong();
    }
}
