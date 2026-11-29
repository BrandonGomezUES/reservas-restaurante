package com.reservas.restaurante.controller;

import com.reservas.restaurante.exception.GlobalExceptionHandler;
import com.reservas.restaurante.exception.ResourceNotFoundException;
import com.reservas.restaurante.model.dto.ClienteRequestDTO;
import com.reservas.restaurante.model.dto.ClienteResponseDTO;
import com.reservas.restaurante.service.ClienteService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("ClienteController")
class ClienteControllerTest {

    private static final String BASE = "/api/v1/clientes";

    private static final String JSON_VALIDO = """
            {"nombre":"Ana","apellido":"López","email":"ana@mail.com","telefono":"7777-0000"}
            """;

    @Mock
    private ClienteService clienteService;

    @InjectMocks
    private ClienteController controller;

    private MockMvc mockMvc;
    private ClienteResponseDTO response;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        response = ClienteResponseDTO.builder().id(1L).nombre("Ana").apellido("López")
                .email("ana@mail.com").telefono("7777-0000").build();
    }

    @Test
    @DisplayName("GET /clientes devuelve 200 con la lista")
    void obtenerTodos() throws Exception {
        when(clienteService.obtenerTodos()).thenReturn(List.of(response));

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value("ana@mail.com"));
    }

    @Test
    @DisplayName("GET /clientes/{id} devuelve 200 con el cliente")
    void obtenerPorId() throws Exception {
        when(clienteService.obtenerPorId(1L)).thenReturn(response);

        mockMvc.perform(get(BASE + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Ana"));
    }

    @Test
    @DisplayName("GET /clientes/{id} devuelve 404 con el cuerpo de error estándar")
    void obtenerPorId_noExiste() throws Exception {
        when(clienteService.obtenerPorId(99L))
                .thenThrow(new ResourceNotFoundException("Cliente no encontrado con ID: 99"));

        mockMvc.perform(get(BASE + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Cliente no encontrado con ID: 99"))
                .andExpect(jsonPath("$.path").value(BASE + "/99"));
    }

    @Test
    @DisplayName("POST /clientes devuelve 201 cuando el cuerpo es válido")
    void crear_ok() throws Exception {
        when(clienteService.crear(any(ClienteRequestDTO.class))).thenReturn(response);

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(JSON_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("ana@mail.com"));
    }

    @Test
    @DisplayName("POST /clientes devuelve 400 con errores por campo cuando el cuerpo está vacío")
    void crear_validacionCamposObligatorios() throws Exception {
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.nombre").value("El nombre es obligatorio"))
                .andExpect(jsonPath("$.errors.apellido").value("El apellido es obligatorio"))
                .andExpect(jsonPath("$.errors.email").value("El email es obligatorio"));

        verify(clienteService, never()).crear(any());
    }

    @Test
    @DisplayName("POST /clientes devuelve 400 cuando el email no tiene formato válido")
    void crear_emailInvalido() throws Exception {
        String json = """
                {"nombre":"Ana","apellido":"López","email":"no-es-un-email"}
                """;

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").value("El email debe ser válido"));
    }

    @Test
    @DisplayName("POST /clientes devuelve 400 cuando el servicio rechaza el email duplicado")
    void crear_emailDuplicado() throws Exception {
        when(clienteService.crear(any(ClienteRequestDTO.class)))
                .thenThrow(new IllegalArgumentException("Ya existe un cliente registrado con el email: ana@mail.com"));

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(JSON_VALIDO))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Ya existe un cliente registrado con el email: ana@mail.com"));
    }

    @Test
    @DisplayName("POST /clientes devuelve 400 'Malformed JSON' cuando el cuerpo no es JSON")
    void crear_jsonMalFormado() throws Exception {
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{ esto no es json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Malformed JSON"));
    }

    @Test
    @DisplayName("POST /clientes devuelve 500 genérico ante una excepción inesperada")
    void crear_errorInesperado() throws Exception {
        when(clienteService.crear(any(ClienteRequestDTO.class))).thenThrow(new RuntimeException("boom"));

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(JSON_VALIDO))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                // el mensaje interno no debe filtrarse al cliente
                .andExpect(jsonPath("$.message").value(
                        "Ocurrió un error inesperado en el servidor. Por favor intenta más tarde."));
    }

    @Test
    @DisplayName("PUT /clientes/{id} devuelve 200 con el cliente actualizado")
    void actualizar_ok() throws Exception {
        when(clienteService.actualizar(eq(1L), any(ClienteRequestDTO.class))).thenReturn(response);

        mockMvc.perform(put(BASE + "/1").contentType(MediaType.APPLICATION_JSON).content(JSON_VALIDO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("PUT /clientes/{id} devuelve 400 si el cuerpo es inválido")
    void actualizar_invalido() throws Exception {
        mockMvc.perform(put(BASE + "/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        verify(clienteService, never()).actualizar(any(), any());
    }

    @Test
    @DisplayName("DELETE /clientes/{id} devuelve 204")
    void eliminar_ok() throws Exception {
        mockMvc.perform(delete(BASE + "/1"))
                .andExpect(status().isNoContent());

        verify(clienteService).eliminar(1L);
    }

    @Test
    @DisplayName("DELETE /clientes/{id} devuelve 409 si el cliente tiene reservas")
    void eliminar_conReservas() throws Exception {
        doThrow(new IllegalStateException("No se puede eliminar el cliente porque tiene reservas asociadas."))
                .when(clienteService).eliminar(1L);

        mockMvc.perform(delete(BASE + "/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.status").value(409));
    }
}
