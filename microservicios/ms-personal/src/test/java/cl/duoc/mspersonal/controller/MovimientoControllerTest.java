package cl.duoc.mspersonal.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.mspersonal.exception.RecursoNoEncontradoException;
import cl.duoc.mspersonal.model.Movimiento;
import cl.duoc.mspersonal.service.MovimientoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MovimientoController.class)
class MovimientoControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private MovimientoService servicio;

    private static final String JSON_VALIDO = """
            {"id":"m1","usuarioUid":"diego","origenId":"hombre","destinoId":"mujer",
             "tipo":"DIRECTO","hora":1000,"autorUid":"ana"}
            """;

    @Test
    void crearDevuelve201() throws Exception {
        when(servicio.crear(any(Movimiento.class))).thenAnswer(inv -> inv.getArgument(0));
        mvc.perform(post("/api/movimientos").contentType(MediaType.APPLICATION_JSON).content(JSON_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.destinoId").value("mujer"));
    }

    @Test
    void tipoNoValidoDevuelve400() throws Exception {
        String json = JSON_VALIDO.replace("DIRECTO", "TELETRANSPORTE");
        mvc.perform(post("/api/movimientos").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.tipo").exists());
    }

    @Test
    void actualizarDevuelve200() throws Exception {
        when(servicio.guardar(eq("m1"), any(Movimiento.class))).thenAnswer(inv -> inv.getArgument(1));
        mvc.perform(put("/api/movimientos/m1").contentType(MediaType.APPLICATION_JSON).content(JSON_VALIDO))
                .andExpect(status().isOk());
    }

    @Test
    void buscarInexistenteDevuelve404() throws Exception {
        when(servicio.buscar("x")).thenThrow(new RecursoNoEncontradoException("No existe"));
        mvc.perform(get("/api/movimientos/x")).andExpect(status().isNotFound());
    }
}
