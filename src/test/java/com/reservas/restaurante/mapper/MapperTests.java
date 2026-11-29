package com.reservas.restaurante.mapper;

import com.reservas.restaurante.model.dto.ClienteRequestDTO;
import com.reservas.restaurante.model.dto.ClienteResponseDTO;
import com.reservas.restaurante.model.dto.MesaRequestDTO;
import com.reservas.restaurante.model.dto.MesaResponseDTO;
import com.reservas.restaurante.model.dto.ReservaRequestDTO;
import com.reservas.restaurante.model.dto.ReservaResponseDTO;
import com.reservas.restaurante.model.dto.TurnoRequestDTO;
import com.reservas.restaurante.model.dto.TurnoResponseDTO;
import com.reservas.restaurante.model.entity.Cliente;
import com.reservas.restaurante.model.entity.Mesa;
import com.reservas.restaurante.model.entity.Reserva;
import com.reservas.restaurante.model.entity.Turno;
import com.reservas.restaurante.model.mapper.ClienteMapper;
import com.reservas.restaurante.model.mapper.MesaMapper;
import com.reservas.restaurante.model.mapper.ReservaMapper;
import com.reservas.restaurante.model.mapper.TurnoMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pruebas de los mappers de MapStruct. Usan las implementaciones generadas
 * en compilación, sin levantar el contexto de Spring.
 */
@DisplayName("Mappers (MapStruct)")
class MapperTests {

    @Nested
    @DisplayName("ClienteMapper")
    class ClienteMapperTest {

        private final ClienteMapper mapper = Mappers.getMapper(ClienteMapper.class);

        @Test
        @DisplayName("toDTO copia todos los campos")
        void toDTO() {
            Cliente cliente = Cliente.builder().id(1L).nombre("Ana").apellido("López")
                    .email("ana@mail.com").telefono("7777-0000").build();

            ClienteResponseDTO dto = mapper.toDTO(cliente);

            assertThat(dto.getId()).isEqualTo(1L);
            assertThat(dto.getNombre()).isEqualTo("Ana");
            assertThat(dto.getApellido()).isEqualTo("López");
            assertThat(dto.getEmail()).isEqualTo("ana@mail.com");
            assertThat(dto.getTelefono()).isEqualTo("7777-0000");
        }

        @Test
        @DisplayName("toDTOList mapea cada elemento")
        void toDTOList() {
            List<Cliente> clientes = List.of(
                    Cliente.builder().id(1L).nombre("Ana").build(),
                    Cliente.builder().id(2L).nombre("Luis").build());

            assertThat(mapper.toDTOList(clientes))
                    .extracting(ClienteResponseDTO::getNombre)
                    .containsExactly("Ana", "Luis");
        }

        @Test
        @DisplayName("toEntity no asigna id y deja las reservas vacías")
        void toEntity() {
            ClienteRequestDTO dto = ClienteRequestDTO.builder().nombre("Ana").apellido("López")
                    .email("ana@mail.com").telefono("7777-0000").build();

            Cliente cliente = mapper.toEntity(dto);

            assertThat(cliente.getId()).isNull();
            assertThat(cliente.getNombre()).isEqualTo("Ana");
            assertThat(cliente.getEmail()).isEqualTo("ana@mail.com");
            assertThat(cliente.getReservas()).isNullOrEmpty();
        }

        @Test
        @DisplayName("updateEntityFromDTO conserva el id y las reservas")
        void updateEntityFromDTO() {
            Reserva reserva = new Reserva();
            Cliente cliente = Cliente.builder().id(7L).nombre("Viejo").apellido("Nombre")
                    .email("viejo@mail.com").build();
            cliente.getReservas().add(reserva);
            ClienteRequestDTO dto = ClienteRequestDTO.builder().nombre("Nuevo").apellido("Apellido")
                    .email("nuevo@mail.com").build();

            mapper.updateEntityFromDTO(dto, cliente);

            assertThat(cliente.getId()).isEqualTo(7L);
            assertThat(cliente.getNombre()).isEqualTo("Nuevo");
            assertThat(cliente.getEmail()).isEqualTo("nuevo@mail.com");
            assertThat(cliente.getReservas()).containsExactly(reserva);
        }
    }

    @Nested
    @DisplayName("MesaMapper")
    class MesaMapperTest {

        private final MesaMapper mapper = Mappers.getMapper(MesaMapper.class);

        @Test
        @DisplayName("toDTO copia todos los campos")
        void toDTO() {
            Mesa mesa = Mesa.builder().id(1L).numeroMesa(5).capacidad(4).ubicacion("Terraza").build();

            MesaResponseDTO dto = mapper.toDTO(mesa);

            assertThat(dto.getId()).isEqualTo(1L);
            assertThat(dto.getNumeroMesa()).isEqualTo(5);
            assertThat(dto.getCapacidad()).isEqualTo(4);
            assertThat(dto.getUbicacion()).isEqualTo("Terraza");
        }

        @Test
        @DisplayName("toEntity no asigna id")
        void toEntity() {
            MesaRequestDTO dto = MesaRequestDTO.builder().numeroMesa(5).capacidad(4).ubicacion("Terraza").build();

            Mesa mesa = mapper.toEntity(dto);

            assertThat(mesa.getId()).isNull();
            assertThat(mesa.getNumeroMesa()).isEqualTo(5);
            assertThat(mesa.getCapacidad()).isEqualTo(4);
            assertThat(mesa.getUbicacion()).isEqualTo("Terraza");
        }

        @Test
        @DisplayName("updateEntityFromDTO conserva el id")
        void updateEntityFromDTO() {
            Mesa mesa = Mesa.builder().id(3L).numeroMesa(1).capacidad(2).ubicacion("Salón").build();
            MesaRequestDTO dto = MesaRequestDTO.builder().numeroMesa(9).capacidad(8).ubicacion("Patio").build();

            mapper.updateEntityFromDTO(dto, mesa);

            assertThat(mesa.getId()).isEqualTo(3L);
            assertThat(mesa.getNumeroMesa()).isEqualTo(9);
            assertThat(mesa.getCapacidad()).isEqualTo(8);
            assertThat(mesa.getUbicacion()).isEqualTo("Patio");
        }
    }

    @Nested
    @DisplayName("TurnoMapper")
    class TurnoMapperTest {

        private final TurnoMapper mapper = Mappers.getMapper(TurnoMapper.class);

        @Test
        @DisplayName("toDTO copia todos los campos")
        void toDTO() {
            Turno turno = Turno.builder().id(1L).nombre("Cena")
                    .horaInicio(LocalTime.of(19, 0)).horaFin(LocalTime.of(22, 0)).build();

            TurnoResponseDTO dto = mapper.toDTO(turno);

            assertThat(dto.getId()).isEqualTo(1L);
            assertThat(dto.getNombre()).isEqualTo("Cena");
            assertThat(dto.getHoraInicio()).isEqualTo(LocalTime.of(19, 0));
            assertThat(dto.getHoraFin()).isEqualTo(LocalTime.of(22, 0));
        }

        @Test
        @DisplayName("toEntity no asigna id")
        void toEntity() {
            TurnoRequestDTO dto = TurnoRequestDTO.builder().nombre("Cena")
                    .horaInicio(LocalTime.of(19, 0)).horaFin(LocalTime.of(22, 0)).build();

            Turno turno = mapper.toEntity(dto);

            assertThat(turno.getId()).isNull();
            assertThat(turno.getNombre()).isEqualTo("Cena");
            assertThat(turno.getHoraInicio()).isEqualTo(LocalTime.of(19, 0));
        }

        @Test
        @DisplayName("updateEntityFromDTO conserva el id")
        void updateEntityFromDTO() {
            Turno turno = Turno.builder().id(4L).nombre("Viejo")
                    .horaInicio(LocalTime.of(8, 0)).horaFin(LocalTime.of(9, 0)).build();
            TurnoRequestDTO dto = TurnoRequestDTO.builder().nombre("Nuevo")
                    .horaInicio(LocalTime.of(12, 0)).horaFin(LocalTime.of(15, 0)).build();

            mapper.updateEntityFromDTO(dto, turno);

            assertThat(turno.getId()).isEqualTo(4L);
            assertThat(turno.getNombre()).isEqualTo("Nuevo");
            assertThat(turno.getHoraFin()).isEqualTo(LocalTime.of(15, 0));
        }
    }

    @Nested
    @DisplayName("ReservaMapper")
    class ReservaMapperTest {

        private final ReservaMapper mapper = Mappers.getMapper(ReservaMapper.class);

        private final LocalDate fecha = LocalDate.of(2030, 1, 15);

        private Reserva reservaCompleta() {
            Cliente cliente = Cliente.builder().id(1L).nombre("Ana").apellido("López").build();
            Mesa mesa = Mesa.builder().id(2L).numeroMesa(5).capacidad(4).ubicacion("Terraza").build();
            Turno turno = Turno.builder().id(3L).nombre("Cena")
                    .horaInicio(LocalTime.of(19, 0)).horaFin(LocalTime.of(22, 0)).build();
            return Reserva.builder().id(10L).fechaReserva(fecha).cantidadPersonas(3)
                    .estado("CONFIRMADA").cliente(cliente).mesa(mesa).turno(turno).build();
        }

        @Test
        @DisplayName("toDTO aplana cliente, mesa y turno")
        void toDTO() {
            ReservaResponseDTO dto = mapper.toDTO(reservaCompleta());

            assertThat(dto.getId()).isEqualTo(10L);
            assertThat(dto.getFechaReserva()).isEqualTo(fecha);
            assertThat(dto.getCantidadPersonas()).isEqualTo(3);
            assertThat(dto.getEstado()).isEqualTo("CONFIRMADA");
            assertThat(dto.getClienteId()).isEqualTo(1L);
            assertThat(dto.getNombreClienteCompleto()).isEqualTo("Ana López");
            assertThat(dto.getMesaId()).isEqualTo(2L);
            assertThat(dto.getNumeroMesa()).isEqualTo(5);
            assertThat(dto.getUbicacionMesa()).isEqualTo("Terraza");
            assertThat(dto.getTurnoId()).isEqualTo(3L);
            assertThat(dto.getNombreTurno()).isEqualTo("Cena");
            assertThat(dto.getHoraInicioTurno()).isEqualTo(LocalTime.of(19, 0));
            assertThat(dto.getHoraFinTurno()).isEqualTo(LocalTime.of(22, 0));
        }

        @Test
        @DisplayName("toDTOList mapea cada reserva")
        void toDTOList() {
            assertThat(mapper.toDTOList(List.of(reservaCompleta(), reservaCompleta()))).hasSize(2);
        }

        @Test
        @DisplayName("toEntity copia fecha y personas, e ignora id, estado y relaciones")
        void toEntity() {
            ReservaRequestDTO dto = ReservaRequestDTO.builder().fechaReserva(fecha).cantidadPersonas(3)
                    .clienteId(1L).mesaId(2L).turnoId(3L).build();

            Reserva reserva = mapper.toEntity(dto);

            assertThat(reserva.getId()).isNull();
            assertThat(reserva.getFechaReserva()).isEqualTo(fecha);
            assertThat(reserva.getCantidadPersonas()).isEqualTo(3);
            assertThat(reserva.getEstado()).isNull();
            assertThat(reserva.getCliente()).isNull();
            assertThat(reserva.getMesa()).isNull();
            assertThat(reserva.getTurno()).isNull();
        }

        @Test
        @DisplayName("updateEntityFromDTO no modifica id, estado ni relaciones")
        void updateEntityFromDTO() {
            Reserva reserva = reservaCompleta();
            Cliente clienteOriginal = reserva.getCliente();
            LocalDate nuevaFecha = fecha.plusDays(5);
            ReservaRequestDTO dto = ReservaRequestDTO.builder().fechaReserva(nuevaFecha).cantidadPersonas(2)
                    .clienteId(99L).mesaId(99L).turnoId(99L).build();

            mapper.updateEntityFromDTO(dto, reserva);

            assertThat(reserva.getFechaReserva()).isEqualTo(nuevaFecha);
            assertThat(reserva.getCantidadPersonas()).isEqualTo(2);
            assertThat(reserva.getId()).isEqualTo(10L);
            assertThat(reserva.getEstado()).isEqualTo("CONFIRMADA");
            assertThat(reserva.getCliente()).isSameAs(clienteOriginal);
        }
    }
}
