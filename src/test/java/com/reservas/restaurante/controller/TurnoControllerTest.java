package com.reservas.restaurante.controller;

import com.reservas.restaurante.exception.GlobalExceptionHandler;
import com.reservas.restaurante.exception.ResourceNotFoundException;
import com.reservas.restaurante.model.dto.TurnoRequestDTO;
import com.reservas.restaurante.model.dto.TurnoResponseDTO;
import com.reservas.restaurante.service.TurnoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("TurnoController")
class TurnoControllerTest {

    private static final String BASE = "/api/v1/turnos";

    private static final String JSON_VALIDO = """
            {"nombre":"Almuerzo","horaInicio":"12:00:00","horaFin":"15:00:00"}
            """;

    @Mock
    private TurnoService turnoService;

    @InjectMocks
    private TurnoController controller;

    private MockMvc mockMvc;
    private TurnoResponseDTO response;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        response = TurnoResponseDTO.builder().id(1L).nombre("Almuerzo")
                .horaInicio(LocalTime.of(12, 0)).horaFin(LocalTime.of(15, 0)).build();
    }

    @Test
    @DisplayName("GET /turnos devuelve 200 con la lista")
    void obtenerTodos() throws Exception {
        when(turnoService.obtenerTodos()).thenReturn(List.of(response));

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Almuerzo"));
    }

    @Test
    @DisplayName("GET /turnos/{id} devuelve 200")
    void obtenerPorId() throws Exception {
        when(turnoService.obtenerPorId(1L)).thenReturn(response);

        mockMvc.perform(get(BASE + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("GET /turnos/{id} devuelve 404 si no existe")
    void obtenerPorId_noExiste() throws Exception {
        when(turnoService.obtenerPorId(99L)).thenThrow(new ResourceNotFoundException("Turno no encontrado con ID: 99"));

        mockMvc.perform(get(BASE + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Turno no encontrado con ID: 99"));
    }

    @Test
    @DisplayName("POST /turnos devuelve 201 con cuerpo válido")
    void crear_ok() throws Exception {
        when(turnoService.crear(any(TurnoRequestDTO.class))).thenReturn(response);

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(JSON_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Almuerzo"));
    }

    @Test
    @DisplayName("POST /turnos devuelve 400 si faltan campos obligatorios")
    void crear_camposObligatorios() throws Exception {
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.nombre").value("El nombre del turno es obligatorio"))
                .andExpect(jsonPath("$.errors.horaInicio").value("La hora de inicio es obligatoria"))
                .andExpect(jsonPath("$.errors.horaFin").value("La hora de fin es obligatoria"));
    }

    @Test
    @DisplayName("POST /turnos devuelve 400 si el servicio rechaza el horario")
    void crear_horarioInvalido() throws Exception {
        when(turnoService.crear(any(TurnoRequestDTO.class)))
                .thenThrow(new IllegalArgumentException("La hora de inicio debe ser anterior a la hora de fin."));

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(JSON_VALIDO))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La hora de inicio debe ser anterior a la hora de fin."));
    }

    @Test
    @DisplayName("POST /turnos devuelve 400 'Malformed JSON' si la hora tiene formato inválido")
    void crear_horaMalFormada() throws Exception {
        String json = """
                {"nombre":"Almuerzo","horaInicio":"no-es-hora","horaFin":"15:00:00"}
                """;

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Malformed JSON"));
    }

    @Test
    @DisplayName("PUT /turnos/{id} devuelve 200")
    void actualizar_ok() throws Exception {
        when(turnoService.actualizar(eq(1L), any(TurnoRequestDTO.class))).thenReturn(response);

        mockMvc.perform(put(BASE + "/1").contentType(MediaType.APPLICATION_JSON).content(JSON_VALIDO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("DELETE /turnos/{id} devuelve 204")
    void eliminar_ok() throws Exception {
        mockMvc.perform(delete(BASE + "/1"))
                .andExpect(status().isNoContent());

        verify(turnoService).eliminar(1L);
    }

    @Test
    @DisplayName("DELETE /turnos/{id} devuelve 409 si el turno tiene reservas")
    void eliminar_conReservas() throws Exception {
        doThrow(new IllegalStateException("No se puede eliminar el turno porque tiene reservas registradas."))
                .when(turnoService).eliminar(1L);

        mockMvc.perform(delete(BASE + "/1"))
                .andExpect(status().isConflict());
    }
}
