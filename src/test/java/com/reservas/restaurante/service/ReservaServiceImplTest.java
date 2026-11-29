package com.reservas.restaurante.service;

import com.reservas.restaurante.exception.ResourceNotFoundException;
import com.reservas.restaurante.model.dto.ReservaRequestDTO;
import com.reservas.restaurante.model.dto.ReservaResponseDTO;
import com.reservas.restaurante.model.entity.Cliente;
import com.reservas.restaurante.model.entity.Mesa;
import com.reservas.restaurante.model.entity.Reserva;
import com.reservas.restaurante.model.entity.Turno;
import com.reservas.restaurante.model.mapper.ReservaMapper;
import com.reservas.restaurante.repository.ClienteRepository;
import com.reservas.restaurante.repository.MesaRepository;
import com.reservas.restaurante.repository.ReservaRepository;
import com.reservas.restaurante.repository.TurnoRepository;
import com.reservas.restaurante.service.impl.ReservaServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReservaServiceImpl")
class ReservaServiceImplTest {

    private static final Long CLIENTE_ID = 1L;
    private static final Long MESA_ID = 2L;
    private static final Long TURNO_ID = 3L;
    private static final Long RESERVA_ID = 10L;

    @Mock
    private ReservaRepository reservaRepository;
    @Mock
    private ClienteRepository clienteRepository;
    @Mock
    private MesaRepository mesaRepository;
    @Mock
    private TurnoRepository turnoRepository;
    @Mock
    private ReservaMapper reservaMapper;

    @InjectMocks
    private ReservaServiceImpl service;

    private LocalDate fecha;
    private Cliente cliente;
    private Mesa mesa;
    private Turno turno;
    private ReservaRequestDTO request;
    private ReservaResponseDTO response;

    @BeforeEach
    void setUp() {
        fecha = LocalDate.now().plusDays(7);

        cliente = Cliente.builder().id(CLIENTE_ID).nombre("Ana").apellido("López").email("ana@mail.com").build();
        mesa = Mesa.builder().id(MESA_ID).numeroMesa(5).capacidad(4).ubicacion("Terraza").build();
        turno = Turno.builder().id(TURNO_ID).nombre("Cena")
                .horaInicio(LocalTime.of(19, 0)).horaFin(LocalTime.of(22, 0)).build();

        request = ReservaRequestDTO.builder()
                .fechaReserva(fecha).cantidadPersonas(4)
                .clienteId(CLIENTE_ID).mesaId(MESA_ID).turnoId(TURNO_ID).build();

        response = ReservaResponseDTO.builder()
                .id(RESERVA_ID).fechaReserva(fecha).cantidadPersonas(4).estado("CONFIRMADA")
                .clienteId(CLIENTE_ID).mesaId(MESA_ID).turnoId(TURNO_ID).build();
    }

    private void stubEntidadesExisten() {
        when(clienteRepository.findById(CLIENTE_ID)).thenReturn(Optional.of(cliente));
        when(mesaRepository.findById(MESA_ID)).thenReturn(Optional.of(mesa));
        when(turnoRepository.findById(TURNO_ID)).thenReturn(Optional.of(turno));
    }

    // ================================================================== consultas
    @Test
    @DisplayName("obtenerTodas: devuelve todas las reservas mapeadas")
    void obtenerTodas() {
        List<Reserva> reservas = List.of(new Reserva());
        when(reservaRepository.findAll()).thenReturn(reservas);
        when(reservaMapper.toDTOList(reservas)).thenReturn(List.of(response));

        assertThat(service.obtenerTodas()).containsExactly(response);
    }

    @Test
    @DisplayName("obtenerPorId: devuelve la reserva cuando existe")
    void obtenerPorId_existente() {
        Reserva reserva = Reserva.builder().id(RESERVA_ID).build();
        when(reservaRepository.findById(RESERVA_ID)).thenReturn(Optional.of(reserva));
        when(reservaMapper.toDTO(reserva)).thenReturn(response);

        assertThat(service.obtenerPorId(RESERVA_ID)).isEqualTo(response);
    }

    @Test
    @DisplayName("obtenerPorId: lanza ResourceNotFoundException cuando no existe")
    void obtenerPorId_noExiste() {
        when(reservaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.obtenerPorId(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("obtenerPorFecha: delega la búsqueda por fecha al repositorio")
    void obtenerPorFecha() {
        List<Reserva> reservas = List.of(new Reserva());
        when(reservaRepository.findByFechaReserva(fecha)).thenReturn(reservas);
        when(reservaMapper.toDTOList(reservas)).thenReturn(List.of(response));

        assertThat(service.obtenerPorFecha(fecha)).containsExactly(response);
    }

    // ================================================================== crear
    @Test
    @DisplayName("crear: guarda la reserva con estado CONFIRMADA y las relaciones asignadas")
    void crear_ok() {
        stubEntidadesExisten();
        when(reservaRepository.existsByMesaIdAndFechaReservaAndTurnoIdAndEstadoNot(
                MESA_ID, fecha, TURNO_ID, "CANCELADA")).thenReturn(false);
        when(reservaMapper.toEntity(request)).thenReturn(new Reserva());
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reservaMapper.toDTO(any(Reserva.class))).thenReturn(response);

        ReservaResponseDTO resultado = service.crear(request);

        assertThat(resultado).isEqualTo(response);

        ArgumentCaptor<Reserva> captor = ArgumentCaptor.forClass(Reserva.class);
        verify(reservaRepository).save(captor.capture());
        Reserva guardada = captor.getValue();
        assertThat(guardada.getEstado()).isEqualTo("CONFIRMADA");
        assertThat(guardada.getCliente()).isSameAs(cliente);
        assertThat(guardada.getMesa()).isSameAs(mesa);
        assertThat(guardada.getTurno()).isSameAs(turno);
    }

    @Test
    @DisplayName("crear: acepta una reserva cuyo número de personas es exactamente la capacidad")
    void crear_capacidadExacta() {
        request.setCantidadPersonas(mesa.getCapacidad());
        stubEntidadesExisten();
        when(reservaRepository.existsByMesaIdAndFechaReservaAndTurnoIdAndEstadoNot(
                MESA_ID, fecha, TURNO_ID, "CANCELADA")).thenReturn(false);
        when(reservaMapper.toEntity(request)).thenReturn(new Reserva());
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reservaMapper.toDTO(any(Reserva.class))).thenReturn(response);

        assertThat(service.crear(request)).isEqualTo(response);
    }

    @Test
    @DisplayName("crear: lanza ResourceNotFoundException si el cliente no existe")
    void crear_clienteNoExiste() {
        when(clienteRepository.findById(CLIENTE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Cliente");

        verifyNoInteractions(mesaRepository, turnoRepository);
        verify(reservaRepository, never()).save(any(Reserva.class));
    }

    @Test
    @DisplayName("crear: lanza ResourceNotFoundException si la mesa no existe")
    void crear_mesaNoExiste() {
        when(clienteRepository.findById(CLIENTE_ID)).thenReturn(Optional.of(cliente));
        when(mesaRepository.findById(MESA_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Mesa");

        verify(reservaRepository, never()).save(any(Reserva.class));
    }

    @Test
    @DisplayName("crear: lanza ResourceNotFoundException si el turno no existe")
    void crear_turnoNoExiste() {
        when(clienteRepository.findById(CLIENTE_ID)).thenReturn(Optional.of(cliente));
        when(mesaRepository.findById(MESA_ID)).thenReturn(Optional.of(mesa));
        when(turnoRepository.findById(TURNO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Turno");

        verify(reservaRepository, never()).save(any(Reserva.class));
    }

    @Test
    @DisplayName("crear: rechaza más personas que la capacidad de la mesa")
    void crear_excedeCapacidad() {
        request.setCantidadPersonas(mesa.getCapacidad() + 1);
        stubEntidadesExisten();

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("excede la capacidad");

        verify(reservaRepository, never()).save(any(Reserva.class));
    }

    @Test
    @DisplayName("crear: rechaza una mesa ya reservada en esa fecha y turno")
    void crear_mesaYaReservada() {
        stubEntidadesExisten();
        when(reservaRepository.existsByMesaIdAndFechaReservaAndTurnoIdAndEstadoNot(
                MESA_ID, fecha, TURNO_ID, "CANCELADA")).thenReturn(true);

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("#5");

        verify(reservaRepository, never()).save(any(Reserva.class));
    }

    // ================================================================== actualizar
    @Test
    @DisplayName("actualizar: actualiza la reserva y reasigna cliente, mesa y turno")
    void actualizar_ok() {
        Reserva existente = Reserva.builder().id(RESERVA_ID).estado("CONFIRMADA").build();
        when(reservaRepository.findById(RESERVA_ID)).thenReturn(Optional.of(existente));
        stubEntidadesExisten();
        when(reservaRepository.existeReservaParaOtraInstancia(MESA_ID, fecha, TURNO_ID, RESERVA_ID))
                .thenReturn(false);
        when(reservaRepository.save(existente)).thenReturn(existente);
        when(reservaMapper.toDTO(existente)).thenReturn(response);

        ReservaResponseDTO resultado = service.actualizar(RESERVA_ID, request);

        assertThat(resultado).isEqualTo(response);
        verify(reservaMapper).updateEntityFromDTO(request, existente);
        assertThat(existente.getCliente()).isSameAs(cliente);
        assertThat(existente.getMesa()).isSameAs(mesa);
        assertThat(existente.getTurno()).isSameAs(turno);
    }

    @Test
    @DisplayName("actualizar: lanza ResourceNotFoundException si la reserva no existe")
    void actualizar_reservaNoExiste() {
        when(reservaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.actualizar(99L, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        verifyNoInteractions(clienteRepository, mesaRepository, turnoRepository);
    }

    @Test
    @DisplayName("actualizar: lanza ResourceNotFoundException si el cliente no existe")
    void actualizar_clienteNoExiste() {
        when(reservaRepository.findById(RESERVA_ID)).thenReturn(Optional.of(new Reserva()));
        when(clienteRepository.findById(CLIENTE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.actualizar(RESERVA_ID, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Cliente");
    }

    @Test
    @DisplayName("actualizar: rechaza más personas que la capacidad de la mesa")
    void actualizar_excedeCapacidad() {
        request.setCantidadPersonas(mesa.getCapacidad() + 1);
        when(reservaRepository.findById(RESERVA_ID)).thenReturn(Optional.of(new Reserva()));
        stubEntidadesExisten();

        assertThatThrownBy(() -> service.actualizar(RESERVA_ID, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("excede la capacidad");

        verify(reservaRepository, never()).save(any(Reserva.class));
    }

    @Test
    @DisplayName("actualizar: rechaza un conflicto con otra reserva de la misma mesa, fecha y turno")
    void actualizar_conflicto() {
        when(reservaRepository.findById(RESERVA_ID)).thenReturn(Optional.of(new Reserva()));
        stubEntidadesExisten();
        when(reservaRepository.existeReservaParaOtraInstancia(MESA_ID, fecha, TURNO_ID, RESERVA_ID))
                .thenReturn(true);

        assertThatThrownBy(() -> service.actualizar(RESERVA_ID, request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no está disponible");

        verify(reservaRepository, never()).save(any(Reserva.class));
    }

    // ================================================================== eliminar
    @Test
    @DisplayName("eliminar: borra la reserva cuando existe")
    void eliminar_ok() {
        when(reservaRepository.existsById(RESERVA_ID)).thenReturn(true);

        service.eliminar(RESERVA_ID);

        verify(reservaRepository).deleteById(RESERVA_ID);
    }

    @Test
    @DisplayName("eliminar: lanza ResourceNotFoundException si no existe")
    void eliminar_noExiste() {
        when(reservaRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.eliminar(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        verify(reservaRepository, never()).deleteById(any(Long.class));
    }
}
