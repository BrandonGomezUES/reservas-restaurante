package com.reservas.restaurante.service;

import com.reservas.restaurante.exception.ResourceNotFoundException;
import com.reservas.restaurante.model.dto.TurnoRequestDTO;
import com.reservas.restaurante.model.dto.TurnoResponseDTO;
import com.reservas.restaurante.model.entity.Reserva;
import com.reservas.restaurante.model.entity.Turno;
import com.reservas.restaurante.model.mapper.TurnoMapper;
import com.reservas.restaurante.repository.TurnoRepository;
import com.reservas.restaurante.service.impl.TurnoServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("TurnoServiceImpl")
class TurnoServiceImplTest {

    @Mock
    private TurnoRepository turnoRepository;

    @Mock
    private TurnoMapper turnoMapper;

    @InjectMocks
    private TurnoServiceImpl service;

    private Turno turno;
    private TurnoRequestDTO request;
    private TurnoResponseDTO response;

    @BeforeEach
    void setUp() {
        turno = Turno.builder().id(1L).nombre("Almuerzo")
                .horaInicio(LocalTime.of(12, 0)).horaFin(LocalTime.of(15, 0)).build();
        request = TurnoRequestDTO.builder().nombre("Almuerzo")
                .horaInicio(LocalTime.of(12, 0)).horaFin(LocalTime.of(15, 0)).build();
        response = TurnoResponseDTO.builder().id(1L).nombre("Almuerzo")
                .horaInicio(LocalTime.of(12, 0)).horaFin(LocalTime.of(15, 0)).build();
    }

    @Test
    @DisplayName("obtenerTodos: devuelve todos los turnos mapeados")
    void obtenerTodos() {
        List<Turno> turnos = List.of(turno);
        when(turnoRepository.findAll()).thenReturn(turnos);
        when(turnoMapper.toDTOList(turnos)).thenReturn(List.of(response));

        assertThat(service.obtenerTodos()).containsExactly(response);
    }

    @Test
    @DisplayName("obtenerPorId: devuelve el turno cuando existe")
    void obtenerPorId_existente() {
        when(turnoRepository.findById(1L)).thenReturn(Optional.of(turno));
        when(turnoMapper.toDTO(turno)).thenReturn(response);

        assertThat(service.obtenerPorId(1L)).isEqualTo(response);
    }

    @Test
    @DisplayName("obtenerPorId: lanza ResourceNotFoundException cuando no existe")
    void obtenerPorId_noExiste() {
        when(turnoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.obtenerPorId(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("crear: guarda un turno con horario válido")
    void crear_ok() {
        when(turnoMapper.toEntity(request)).thenReturn(turno);
        when(turnoRepository.save(turno)).thenReturn(turno);
        when(turnoMapper.toDTO(turno)).thenReturn(response);

        assertThat(service.crear(request)).isEqualTo(response);
        verify(turnoRepository).save(turno);
    }

    @Test
    @DisplayName("crear: rechaza hora de inicio posterior a la de fin")
    void crear_inicioDespuesDeFin() {
        request.setHoraInicio(LocalTime.of(16, 0));
        request.setHoraFin(LocalTime.of(10, 0));

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("anterior");

        verify(turnoRepository, never()).save(any(Turno.class));
    }

    @Test
    @DisplayName("crear: rechaza hora de inicio igual a la de fin")
    void crear_inicioIgualAFin() {
        request.setHoraInicio(LocalTime.of(12, 0));
        request.setHoraFin(LocalTime.of(12, 0));

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(IllegalArgumentException.class);

        verify(turnoRepository, never()).save(any(Turno.class));
    }

    @Test
    @DisplayName("actualizar: actualiza un turno existente con horario válido")
    void actualizar_ok() {
        when(turnoRepository.findById(1L)).thenReturn(Optional.of(turno));
        when(turnoRepository.save(turno)).thenReturn(turno);
        when(turnoMapper.toDTO(turno)).thenReturn(response);

        assertThat(service.actualizar(1L, request)).isEqualTo(response);
        verify(turnoMapper).updateEntityFromDTO(request, turno);
    }

    @Test
    @DisplayName("actualizar: lanza ResourceNotFoundException si el turno no existe")
    void actualizar_noExiste() {
        when(turnoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.actualizar(99L, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("actualizar: rechaza un horario inválido y no guarda")
    void actualizar_horarioInvalido() {
        request.setHoraInicio(LocalTime.of(20, 0));
        request.setHoraFin(LocalTime.of(18, 0));
        when(turnoRepository.findById(1L)).thenReturn(Optional.of(turno));

        assertThatThrownBy(() -> service.actualizar(1L, request))
                .isInstanceOf(IllegalArgumentException.class);

        verify(turnoRepository, never()).save(any(Turno.class));
    }

    @Test
    @DisplayName("eliminar: borra un turno sin reservas")
    void eliminar_ok() {
        when(turnoRepository.findById(1L)).thenReturn(Optional.of(turno));

        service.eliminar(1L);

        verify(turnoRepository).delete(turno);
    }

    @Test
    @DisplayName("eliminar: lanza ResourceNotFoundException si no existe")
    void eliminar_noExiste() {
        when(turnoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.eliminar(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("eliminar: no permite borrar un turno con reservas")
    void eliminar_conReservas() {
        turno.getReservas().add(new Reserva());
        when(turnoRepository.findById(1L)).thenReturn(Optional.of(turno));

        assertThatThrownBy(() -> service.eliminar(1L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("reservas");

        verify(turnoRepository, never()).delete(any(Turno.class));
    }
}
