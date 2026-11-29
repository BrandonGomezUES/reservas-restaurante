package com.reservas.restaurante.controller;

import com.reservas.restaurante.exception.GlobalExceptionHandler;
import com.reservas.restaurante.exception.ResourceNotFoundException;
import com.reservas.restaurante.model.dto.MesaRequestDTO;
import com.reservas.restaurante.model.dto.MesaResponseDTO;
import com.reservas.restaurante.service.MesaService;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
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
@DisplayName("MesaController")
class MesaControllerTest {

    private static final String BASE = "/api/v1/mesas";

    private static final String JSON_VALIDO = """
            {"numeroMesa":5,"capacidad":4,"ubicacion":"Terraza"}
            """;

    @Mock
    private MesaService mesaService;

    @InjectMocks
    private MesaController controller;

    private MockMvc mockMvc;
    private MesaResponseDTO response;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        response = MesaResponseDTO.builder().id(1L).numeroMesa(5).capacidad(4).ubicacion("Terraza").build();
    }

    @Test
    @DisplayName("GET /mesas sin filtro devuelve todas las mesas")
    void obtenerTodas() throws Exception {
        when(mesaService.obtenerTodas()).thenReturn(List.of(response));

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numeroMesa").value(5));

        verify(mesaService, never()).obtenerPorUbicacion(anyString());
    }

    @Test
    @DisplayName("GET /mesas?ubicacion=X filtra por ubicación")
    void obtenerPorUbicacion() throws Exception {
        when(mesaService.obtenerPorUbicacion("Terraza")).thenReturn(List.of(response));

        mockMvc.perform(get(BASE).param("ubicacion", "Terraza"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ubicacion").value("Terraza"));

        verify(mesaService, never()).obtenerTodas();
    }

    @Test
    @DisplayName("GET /mesas?ubicacion= (en blanco) se trata como sin filtro")
    void obtenerConUbicacionEnBlanco() throws Exception {
        when(mesaService.obtenerTodas()).thenReturn(List.of(response));

        mockMvc.perform(get(BASE).param("ubicacion", "   "))
                .andExpect(status().isOk());

        verify(mesaService).obtenerTodas();
        verify(mesaService, never()).obtenerPorUbicacion(anyString());
    }

    @Test
    @DisplayName("GET /mesas/{id} devuelve 200")
    void obtenerPorId() throws Exception {
        when(mesaService.obtenerPorId(1L)).thenReturn(response);

        mockMvc.perform(get(BASE + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("GET /mesas/{id} devuelve 404 si no existe")
    void obtenerPorId_noExiste() throws Exception {
        when(mesaService.obtenerPorId(99L)).thenThrow(new ResourceNotFoundException("Mesa no encontrada con ID: 99"));

        mockMvc.perform(get(BASE + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Mesa no encontrada con ID: 99"));
    }

    @Test
    @DisplayName("POST /mesas devuelve 201 con cuerpo válido")
    void crear_ok() throws Exception {
        when(mesaService.crear(any(MesaRequestDTO.class))).thenReturn(response);

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(JSON_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numeroMesa").value(5));
    }

    @Test
    @DisplayName("POST /mesas devuelve 400 si faltan campos obligatorios")
    void crear_camposObligatorios() throws Exception {
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.numeroMesa").value("El número de mesa es obligatorio"))
                .andExpect(jsonPath("$.errors.capacidad").value("La capacidad es obligatoria"));
    }

    @Test
    @DisplayName("POST /mesas devuelve 400 si la capacidad es 0")
    void crear_capacidadCero() throws Exception {
        String json = """
                {"numeroMesa":5,"capacidad":0}
                """;

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.capacidad").value("La capacidad debe ser de al menos 1 persona"));
    }

    @Test
    @DisplayName("POST /mesas devuelve 400 si el número de mesa ya existe")
    void crear_numeroDuplicado() throws Exception {
        when(mesaService.crear(any(MesaRequestDTO.class)))
                .thenThrow(new IllegalArgumentException("Ya existe una mesa registrada con el número: 5"));

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(JSON_VALIDO))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Ya existe una mesa registrada con el número: 5"));
    }

    @Test
    @DisplayName("PUT /mesas/{id} devuelve 200")
    void actualizar_ok() throws Exception {
        when(mesaService.actualizar(org.mockito.ArgumentMatchers.eq(1L), any(MesaRequestDTO.class)))
                .thenReturn(response);

        mockMvc.perform(put(BASE + "/1").contentType(MediaType.APPLICATION_JSON).content(JSON_VALIDO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("DELETE /mesas/{id} devuelve 204")
    void eliminar_ok() throws Exception {
        mockMvc.perform(delete(BASE + "/1"))
                .andExpect(status().isNoContent());

        verify(mesaService).eliminar(1L);
    }

    @Test
    @DisplayName("DELETE /mesas/{id} devuelve 409 si la mesa tiene reservas")
    void eliminar_conReservas() throws Exception {
        doThrow(new IllegalStateException("No se puede eliminar la mesa #5 porque tiene reservas registradas."))
                .when(mesaService).eliminar(1L);

        mockMvc.perform(delete(BASE + "/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflict"));
    }
}
