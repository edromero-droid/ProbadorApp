package cl.duoc.msincidencias.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.msincidencias.exception.RecursoNoEncontradoException;
import cl.duoc.msincidencias.model.Incidencia;
import cl.duoc.msincidencias.service.IncidenciaService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(IncidenciaController.class)
class IncidenciaControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private IncidenciaService servicio;

    private static final String JSON_VALIDO = """
            {"id":"a","probadorId":"mujer-1","tipo":"PROBADOR_SUCIO",
             "descripcion":"Hay restos de papel en el piso","usuarioUid":"camila","fecha":1000,"abierta":true}
            """;

    @Test
    void listarDevuelveLasIncidencias() throws Exception {
        Incidencia i = new Incidencia();
        i.setId("a");
        when(servicio.listar(null, null)).thenReturn(List.of(i));
        mvc.perform(get("/api/incidencias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("a"));
    }

    @Test
    void crearDevuelve201() throws Exception {
        when(servicio.crear(any(Incidencia.class))).thenAnswer(inv -> inv.getArgument(0));
        mvc.perform(post("/api/incidencias").contentType(MediaType.APPLICATION_JSON).content(JSON_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.probadorId").value("mujer-1"));
    }

    @Test
    void crearConDescripcionCortaDevuelve400() throws Exception {
        String json = JSON_VALIDO.replace("Hay restos de papel en el piso", "corta");
        mvc.perform(post("/api/incidencias").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.descripcion").exists());
    }

    @Test
    void eliminarInexistenteDevuelve404() throws Exception {
        doThrow(new RecursoNoEncontradoException("No existe")).when(servicio).eliminar("x");
        mvc.perform(delete("/api/incidencias/x")).andExpect(status().isNotFound());
    }
}
