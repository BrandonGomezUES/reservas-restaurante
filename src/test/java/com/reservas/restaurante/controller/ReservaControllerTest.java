package com.reservas.restaurante.controller;

import com.reservas.restaurante.exception.GlobalExceptionHandler;
import com.reservas.restaurante.exception.ResourceNotFoundException;
import com.reservas.restaurante.model.dto.ReservaRequestDTO;
import com.reservas.restaurante.model.dto.ReservaResponseDTO;
import com.reservas.restaurante.service.ReservaService;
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

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReservaController")
class ReservaControllerTest {

    private static final String BASE = "/api/v1/reservas";

    @Mock
    private ReservaService reservaService;

    @InjectMocks
    private ReservaController controller;

    private MockMvc mockMvc;
    private ReservaResponseDTO response;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        response = ReservaResponseDTO.builder()
                .id(10L).fechaReserva(LocalDate.of(2030, 1, 15)).cantidadPersonas(3).estado("CONFIRMADA")
                .clienteId(1L).nombreClienteCompleto("Ana López")
                .mesaId(2L).numeroMesa(5).ubicacionMesa("Terraza")
                .turnoId(3L).nombreTurno("Cena")
                .horaInicioTurno(LocalTime.of(19, 0)).horaFinTurno(LocalTime.of(22, 0))
                .build();
    }

    /** Cuerpo JSON válido con una fecha siempre futura (la validación es @FutureOrPresent). */
    private String jsonValido() {
        return """
                {"fechaReserva":"%s","cantidadPersonas":3,"clienteId":1,"mesaId":2,"turnoId":3}
                """.formatted(LocalDate.now().plusDays(10));
    }

    @Test
    @DisplayName("GET /reservas sin filtro devuelve todas las reservas")
    void obtenerTodas() throws Exception {
        when(reservaService.obtenerTodas()).thenReturn(List.of(response));

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("CONFIRMADA"))
                .andExpect(jsonPath("$[0].nombreClienteCompleto").value("Ana López"));

        verify(reservaService, never()).obtenerPorFecha(any());
    }

    @Test
    @DisplayName("GET /reservas?fecha=YYYY-MM-DD filtra por fecha")
    void obtenerPorFecha() throws Exception {
        LocalDate fecha = LocalDate.of(2030, 1, 15);
        when(reservaService.obtenerPorFecha(fecha)).thenReturn(List.of(response));

        mockMvc.perform(get(BASE).param("fecha", "2030-01-15"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));

        verify(reservaService, never()).obtenerTodas();
    }

    @Test
    @DisplayName("GET /reservas/{id} devuelve 200 con la reserva aplanada")
    void obtenerPorId() throws Exception {
        when(reservaService.obtenerPorId(10L)).thenReturn(response);

        mockMvc.perform(get(BASE + "/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroMesa").value(5))
                .andExpect(jsonPath("$.nombreTurno").value("Cena"))
                .andExpect(jsonPath("$.fechaReserva").value("2030-01-15"));
    }

    @Test
    @DisplayName("GET /reservas/{id} devuelve 404 si no existe")
    void obtenerPorId_noExiste() throws Exception {
        when(reservaService.obtenerPorId(99L))
                .thenThrow(new ResourceNotFoundException("Reserva no encontrada con ID: 99"));

        mockMvc.perform(get(BASE + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Reserva no encontrada con ID: 99"));
    }

    @Test
    @DisplayName("POST /reservas devuelve 201 con cuerpo válido")
    void crear_ok() throws Exception {
        when(reservaService.crear(any(ReservaRequestDTO.class))).thenReturn(response);

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(jsonValido()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.estado").value("CONFIRMADA"));
    }

    @Test
    @DisplayName("POST /reservas devuelve 400 si faltan todos los campos")
    void crear_camposObligatorios() throws Exception {
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.fechaReserva").value("La fecha es obligatoria"))
                .andExpect(jsonPath("$.errors.cantidadPersonas").value("La cantidad de personas es obligatoria"))
                .andExpect(jsonPath("$.errors.clienteId").value("El ID del cliente es obligatorio"))
                .andExpect(jsonPath("$.errors.mesaId").value("El ID de la mesa es obligatorio"))
                .andExpect(jsonPath("$.errors.turnoId").value("El ID del turno es obligatorio"));

        verify(reservaService, never()).crear(any());
    }

    @Test
    @DisplayName("POST /reservas devuelve 400 si la fecha está en el pasado")
    void crear_fechaPasada() throws Exception {
        String json = """
                {"fechaReserva":"%s","cantidadPersonas":3,"clienteId":1,"mesaId":2,"turnoId":3}
                """.formatted(LocalDate.now().minusDays(1));

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.fechaReserva").value("La fecha debe ser presente o futura"));
    }

    @Test
    @DisplayName("POST /reservas devuelve 400 si la cantidad de personas es 0")
    void crear_cantidadCero() throws Exception {
        String json = """
                {"fechaReserva":"%s","cantidadPersonas":0,"clienteId":1,"mesaId":2,"turnoId":3}
                """.formatted(LocalDate.now().plusDays(1));

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.cantidadPersonas").value("La reserva debe ser para al menos 1 persona"));
    }

    @Test
    @DisplayName("POST /reservas devuelve 409 si la mesa ya está reservada")
    void crear_mesaOcupada() throws Exception {
        when(reservaService.crear(any(ReservaRequestDTO.class)))
                .thenThrow(new IllegalStateException("La mesa #5 ya está reservada para esa fecha y turno."));

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(jsonValido()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("La mesa #5 ya está reservada para esa fecha y turno."));
    }

    @Test
    @DisplayName("POST /reservas devuelve 400 si se excede la capacidad de la mesa")
    void crear_excedeCapacidad() throws Exception {
        when(reservaService.crear(any(ReservaRequestDTO.class)))
                .thenThrow(new IllegalArgumentException("La cantidad de personas (9) excede la capacidad máxima de la mesa (4)"));

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(jsonValido()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    @DisplayName("POST /reservas devuelve 404 si el cliente no existe")
    void crear_clienteNoExiste() throws Exception {
        when(reservaService.crear(any(ReservaRequestDTO.class)))
                .thenThrow(new ResourceNotFoundException("Cliente no encontrado con ID: 1"));

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(jsonValido()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PUT /reservas/{id} devuelve 200")
    void actualizar_ok() throws Exception {
        when(reservaService.actualizar(eq(10L), any(ReservaRequestDTO.class))).thenReturn(response);

        mockMvc.perform(put(BASE + "/10").contentType(MediaType.APPLICATION_JSON).content(jsonValido()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));
    }

    @Test
    @DisplayName("PUT /reservas/{id} devuelve 409 si hay conflicto de disponibilidad")
    void actualizar_conflicto() throws Exception {
        when(reservaService.actualizar(eq(10L), any(ReservaRequestDTO.class)))
                .thenThrow(new IllegalStateException("La mesa #5 no está disponible en la fecha y turno indicados."));

        mockMvc.perform(put(BASE + "/10").contentType(MediaType.APPLICATION_JSON).content(jsonValido()))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("DELETE /reservas/{id} devuelve 204")
    void eliminar_ok() throws Exception {
        mockMvc.perform(delete(BASE + "/10"))
                .andExpect(status().isNoContent());

        verify(reservaService).eliminar(10L);
    }

    @Test
    @DisplayName("DELETE /reservas/{id} devuelve 404 si no existe")
    void eliminar_noExiste() throws Exception {
        doThrow(new ResourceNotFoundException("No se puede eliminar. Reserva no encontrada con ID: 99"))
                .when(reservaService).eliminar(99L);

        mockMvc.perform(delete(BASE + "/99"))
                .andExpect(status().isNotFound());
    }
}
