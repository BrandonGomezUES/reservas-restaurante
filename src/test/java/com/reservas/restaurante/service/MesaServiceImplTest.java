package com.reservas.restaurante.service;

import com.reservas.restaurante.exception.ResourceNotFoundException;
import com.reservas.restaurante.model.dto.MesaRequestDTO;
import com.reservas.restaurante.model.dto.MesaResponseDTO;
import com.reservas.restaurante.model.entity.Mesa;
import com.reservas.restaurante.model.entity.Reserva;
import com.reservas.restaurante.model.mapper.MesaMapper;
import com.reservas.restaurante.repository.MesaRepository;
import com.reservas.restaurante.service.impl.MesaServiceImpl;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MesaServiceImpl")
class MesaServiceImplTest {

    @Mock
    private MesaRepository mesaRepository;

    @Mock
    private MesaMapper mesaMapper;

    @InjectMocks
    private MesaServiceImpl service;

    private Mesa mesa;
    private MesaRequestDTO request;
    private MesaResponseDTO response;

    @BeforeEach
    void setUp() {
        mesa = Mesa.builder().id(1L).numeroMesa(5).capacidad(4).ubicacion("Terraza").build();
        request = MesaRequestDTO.builder().numeroMesa(5).capacidad(4).ubicacion("Terraza").build();
        response = MesaResponseDTO.builder().id(1L).numeroMesa(5).capacidad(4).ubicacion("Terraza").build();
    }

    @Test
    @DisplayName("obtenerTodas: devuelve todas las mesas mapeadas")
    void obtenerTodas() {
        List<Mesa> mesas = List.of(mesa);
        when(mesaRepository.findAll()).thenReturn(mesas);
        when(mesaMapper.toDTOList(mesas)).thenReturn(List.of(response));

        assertThat(service.obtenerTodas()).containsExactly(response);
    }

    @Test
    @DisplayName("obtenerPorId: devuelve la mesa cuando existe")
    void obtenerPorId_existente() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(mesaMapper.toDTO(mesa)).thenReturn(response);

        assertThat(service.obtenerPorId(1L)).isEqualTo(response);
    }

    @Test
    @DisplayName("obtenerPorId: lanza ResourceNotFoundException cuando no existe")
    void obtenerPorId_noExiste() {
        when(mesaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.obtenerPorId(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("obtenerPorUbicacion: filtra por ubicación")
    void obtenerPorUbicacion() {
        List<Mesa> mesas = List.of(mesa);
        when(mesaRepository.findByUbicacion("Terraza")).thenReturn(mesas);
        when(mesaMapper.toDTOList(mesas)).thenReturn(List.of(response));

        assertThat(service.obtenerPorUbicacion("Terraza")).containsExactly(response);
    }

    @Test
    @DisplayName("crear: guarda la mesa cuando el número está libre")
    void crear_ok() {
        when(mesaRepository.existsByNumeroMesa(5)).thenReturn(false);
        when(mesaMapper.toEntity(request)).thenReturn(mesa);
        when(mesaRepository.save(mesa)).thenReturn(mesa);
        when(mesaMapper.toDTO(mesa)).thenReturn(response);

        assertThat(service.crear(request)).isEqualTo(response);
        verify(mesaRepository).save(mesa);
    }

    @Test
    @DisplayName("crear: rechaza un número de mesa duplicado")
    void crear_numeroDuplicado() {
        when(mesaRepository.existsByNumeroMesa(5)).thenReturn(true);

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("5");

        verify(mesaRepository, never()).save(any(Mesa.class));
    }

    @Test
    @DisplayName("actualizar: conserva el mismo número de mesa sin consultar duplicados")
    void actualizar_mismoNumero() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(mesaRepository.save(mesa)).thenReturn(mesa);
        when(mesaMapper.toDTO(mesa)).thenReturn(response);

        assertThat(service.actualizar(1L, request)).isEqualTo(response);
        verify(mesaRepository, never()).existsByNumeroMesa(anyInt());
        verify(mesaMapper).updateEntityFromDTO(request, mesa);
    }

    @Test
    @DisplayName("actualizar: permite cambiar a un número libre")
    void actualizar_numeroNuevoLibre() {
        request.setNumeroMesa(10);
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(mesaRepository.existsByNumeroMesa(10)).thenReturn(false);
        when(mesaRepository.save(mesa)).thenReturn(mesa);
        when(mesaMapper.toDTO(mesa)).thenReturn(response);

        assertThat(service.actualizar(1L, request)).isEqualTo(response);
    }

    @Test
    @DisplayName("actualizar: rechaza un número que pertenece a otra mesa")
    void actualizar_numeroEnUso() {
        request.setNumeroMesa(10);
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));
        when(mesaRepository.existsByNumeroMesa(10)).thenReturn(true);

        assertThatThrownBy(() -> service.actualizar(1L, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("10");

        verify(mesaRepository, never()).save(any(Mesa.class));
    }

    @Test
    @DisplayName("actualizar: lanza ResourceNotFoundException si la mesa no existe")
    void actualizar_noExiste() {
        when(mesaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.actualizar(99L, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("eliminar: borra una mesa sin reservas")
    void eliminar_ok() {
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        service.eliminar(1L);

        verify(mesaRepository).delete(mesa);
    }

    @Test
    @DisplayName("eliminar: lanza ResourceNotFoundException si no existe")
    void eliminar_noExiste() {
        when(mesaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.eliminar(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("eliminar: no permite borrar una mesa con reservas")
    void eliminar_conReservas() {
        mesa.getReservas().add(new Reserva());
        when(mesaRepository.findById(1L)).thenReturn(Optional.of(mesa));

        assertThatThrownBy(() -> service.eliminar(1L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("#5");

        verify(mesaRepository, never()).delete(any(Mesa.class));
    }
}
