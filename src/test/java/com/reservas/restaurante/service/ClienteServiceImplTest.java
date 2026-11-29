package com.reservas.restaurante.service;

import com.reservas.restaurante.exception.ResourceNotFoundException;
import com.reservas.restaurante.model.dto.ClienteRequestDTO;
import com.reservas.restaurante.model.dto.ClienteResponseDTO;
import com.reservas.restaurante.model.entity.Cliente;
import com.reservas.restaurante.model.entity.Reserva;
import com.reservas.restaurante.model.mapper.ClienteMapper;
import com.reservas.restaurante.repository.ClienteRepository;
import com.reservas.restaurante.service.impl.ClienteServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ClienteServiceImpl")
class ClienteServiceImplTest {

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private ClienteMapper clienteMapper;

    @InjectMocks
    private ClienteServiceImpl service;

    private Cliente cliente;
    private ClienteRequestDTO request;
    private ClienteResponseDTO response;

    @BeforeEach
    void setUp() {
        cliente = Cliente.builder()
                .id(1L).nombre("Ana").apellido("López")
                .email("ana@mail.com").telefono("7777-0000").build();

        request = ClienteRequestDTO.builder()
                .nombre("Ana").apellido("López")
                .email("ana@mail.com").telefono("7777-0000").build();

        response = ClienteResponseDTO.builder()
                .id(1L).nombre("Ana").apellido("López")
                .email("ana@mail.com").telefono("7777-0000").build();
    }

    // ------------------------------------------------------------------ obtenerTodos
    @Test
    @DisplayName("obtenerTodos: devuelve la lista mapeada a DTO")
    void obtenerTodos_devuelveListaMapeada() {
        List<Cliente> entidades = List.of(cliente);
        when(clienteRepository.findAll()).thenReturn(entidades);
        when(clienteMapper.toDTOList(entidades)).thenReturn(List.of(response));

        List<ClienteResponseDTO> resultado = service.obtenerTodos();

        assertThat(resultado).containsExactly(response);
    }

    // ------------------------------------------------------------------ obtenerPorId
    @Test
    @DisplayName("obtenerPorId: devuelve el cliente cuando existe")
    void obtenerPorId_existente() {
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(clienteMapper.toDTO(cliente)).thenReturn(response);

        assertThat(service.obtenerPorId(1L)).isEqualTo(response);
    }

    @Test
    @DisplayName("obtenerPorId: lanza ResourceNotFoundException cuando no existe")
    void obtenerPorId_noExiste() {
        when(clienteRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.obtenerPorId(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    // ------------------------------------------------------------------ crear
    @Test
    @DisplayName("crear: guarda y devuelve el cliente cuando el email es nuevo")
    void crear_ok() {
        when(clienteRepository.existsByEmail("ana@mail.com")).thenReturn(false);
        when(clienteMapper.toEntity(request)).thenReturn(cliente);
        when(clienteRepository.save(cliente)).thenReturn(cliente);
        when(clienteMapper.toDTO(cliente)).thenReturn(response);

        ClienteResponseDTO resultado = service.crear(request);

        assertThat(resultado).isEqualTo(response);
        verify(clienteRepository).save(cliente);
    }

    @Test
    @DisplayName("crear: rechaza un email ya registrado y no guarda nada")
    void crear_emailDuplicado() {
        when(clienteRepository.existsByEmail("ana@mail.com")).thenReturn(true);

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ana@mail.com");

        verify(clienteRepository, never()).save(any(Cliente.class));
    }

    // ------------------------------------------------------------------ actualizar
    @Test
    @DisplayName("actualizar: permite conservar el mismo email sin consultar duplicados")
    void actualizar_mismoEmail() {
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(clienteRepository.save(cliente)).thenReturn(cliente);
        when(clienteMapper.toDTO(cliente)).thenReturn(response);

        ClienteResponseDTO resultado = service.actualizar(1L, request);

        assertThat(resultado).isEqualTo(response);
        verify(clienteRepository, never()).existsByEmail(anyString());
        verify(clienteMapper).updateEntityFromDTO(request, cliente);
    }

    @Test
    @DisplayName("actualizar: el mismo email con distinta capitalización no cuenta como cambio")
    void actualizar_mismoEmailDistintaCapitalizacion() {
        request.setEmail("ANA@MAIL.COM");
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(clienteRepository.save(cliente)).thenReturn(cliente);
        when(clienteMapper.toDTO(cliente)).thenReturn(response);

        service.actualizar(1L, request);

        verify(clienteRepository, never()).existsByEmail(anyString());
    }

    @Test
    @DisplayName("actualizar: permite cambiar a un email que está libre")
    void actualizar_emailNuevoLibre() {
        request.setEmail("nuevo@mail.com");
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(clienteRepository.existsByEmail("nuevo@mail.com")).thenReturn(false);
        when(clienteRepository.save(cliente)).thenReturn(cliente);
        when(clienteMapper.toDTO(cliente)).thenReturn(response);

        assertThat(service.actualizar(1L, request)).isEqualTo(response);
        verify(clienteRepository).save(cliente);
    }

    @Test
    @DisplayName("actualizar: rechaza un email que pertenece a otro cliente")
    void actualizar_emailEnUso() {
        request.setEmail("otro@mail.com");
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(clienteRepository.existsByEmail("otro@mail.com")).thenReturn(true);

        assertThatThrownBy(() -> service.actualizar(1L, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("otro@mail.com");

        verify(clienteRepository, never()).save(any(Cliente.class));
    }

    @Test
    @DisplayName("actualizar: lanza ResourceNotFoundException si el cliente no existe")
    void actualizar_noExiste() {
        when(clienteRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.actualizar(99L, request))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(clienteRepository, never()).save(any(Cliente.class));
    }

    // ------------------------------------------------------------------ eliminar
    @Test
    @DisplayName("eliminar: borra el cliente que no tiene reservas")
    void eliminar_ok() {
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));

        service.eliminar(1L);

        verify(clienteRepository).delete(cliente);
    }

    @Test
    @DisplayName("eliminar: lanza ResourceNotFoundException si no existe")
    void eliminar_noExiste() {
        when(clienteRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.eliminar(99L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(clienteRepository, never()).delete(any(Cliente.class));
    }

    @Test
    @DisplayName("eliminar: no permite borrar un cliente con reservas asociadas")
    void eliminar_conReservas() {
        cliente.getReservas().add(new Reserva());
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));

        assertThatThrownBy(() -> service.eliminar(1L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("reservas");

        verify(clienteRepository, never()).delete(any(Cliente.class));
    }
}
