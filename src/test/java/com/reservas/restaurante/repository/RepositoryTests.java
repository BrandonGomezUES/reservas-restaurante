package com.reservas.restaurante.repository;

import com.reservas.restaurante.model.entity.Cliente;
import com.reservas.restaurante.model.entity.Mesa;
import com.reservas.restaurante.model.entity.Reserva;
import com.reservas.restaurante.model.entity.Turno;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Pruebas de la capa de persistencia con H2 en memoria (@DataJpaTest).
 * Verifican las consultas derivadas, la consulta @Query personalizada y las restricciones únicas.
 */
@DataJpaTest
@DisplayName("Repositorios (JPA + H2)")
class RepositoryTests {

    @Autowired
    private ClienteRepository clienteRepository;
    @Autowired
    private MesaRepository mesaRepository;
    @Autowired
    private TurnoRepository turnoRepository;
    @Autowired
    private ReservaRepository reservaRepository;

    private Cliente ana;
    private Cliente luis;
    private Mesa mesa1;
    private Mesa mesa2;
    private Turno almuerzo;
    private Turno cena;
    private LocalDate fecha;

    @BeforeEach
    void setUp() {
        fecha = LocalDate.now().plusDays(5);

        ana = clienteRepository.save(Cliente.builder().nombre("Ana").apellido("López")
                .email("ana@mail.com").build());
        luis = clienteRepository.save(Cliente.builder().nombre("Luis").apellido("Pérez")
                .email("luis@mail.com").build());

        mesa1 = mesaRepository.save(Mesa.builder().numeroMesa(1).capacidad(4).ubicacion("Terraza").build());
        mesa2 = mesaRepository.save(Mesa.builder().numeroMesa(2).capacidad(2).ubicacion("Salón").build());

        almuerzo = turnoRepository.save(Turno.builder().nombre("Almuerzo")
                .horaInicio(LocalTime.of(12, 0)).horaFin(LocalTime.of(15, 0)).build());
        cena = turnoRepository.save(Turno.builder().nombre("Cena")
                .horaInicio(LocalTime.of(19, 0)).horaFin(LocalTime.of(22, 0)).build());
    }

    private Reserva guardarReserva(Cliente c, Mesa m, Turno t, LocalDate f, String estado) {
        return reservaRepository.saveAndFlush(Reserva.builder()
                .cliente(c).mesa(m).turno(t).fechaReserva(f)
                .cantidadPersonas(2).estado(estado).build());
    }

    // ================================================================== Cliente
    @Test
    @DisplayName("Cliente: findByEmail y existsByEmail")
    void cliente_buscarPorEmail() {
        assertThat(clienteRepository.findByEmail("ana@mail.com")).get()
                .extracting(Cliente::getNombre).isEqualTo("Ana");
        assertThat(clienteRepository.findByEmail("nadie@mail.com")).isEmpty();
        assertThat(clienteRepository.existsByEmail("luis@mail.com")).isTrue();
        assertThat(clienteRepository.existsByEmail("nadie@mail.com")).isFalse();
    }

    @Test
    @DisplayName("Cliente: el email es único a nivel de base de datos")
    void cliente_emailUnico() {
        Cliente duplicado = Cliente.builder().nombre("Otra").apellido("Persona").email("ana@mail.com").build();

        assertThatThrownBy(() -> clienteRepository.saveAndFlush(duplicado))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // ================================================================== Mesa
    @Test
    @DisplayName("Mesa: findByNumeroMesa y existsByNumeroMesa")
    void mesa_buscarPorNumero() {
        assertThat(mesaRepository.findByNumeroMesa(1)).get()
                .extracting(Mesa::getUbicacion).isEqualTo("Terraza");
        assertThat(mesaRepository.findByNumeroMesa(99)).isEmpty();
        assertThat(mesaRepository.existsByNumeroMesa(2)).isTrue();
        assertThat(mesaRepository.existsByNumeroMesa(99)).isFalse();
    }

    @Test
    @DisplayName("Mesa: findByUbicacion filtra correctamente")
    void mesa_buscarPorUbicacion() {
        assertThat(mesaRepository.findByUbicacion("Terraza")).containsExactly(mesa1);
        assertThat(mesaRepository.findByUbicacion("Patio")).isEmpty();
    }

    @Test
    @DisplayName("Mesa: el número de mesa es único a nivel de base de datos")
    void mesa_numeroUnico() {
        Mesa duplicada = Mesa.builder().numeroMesa(1).capacidad(6).build();

        assertThatThrownBy(() -> mesaRepository.saveAndFlush(duplicada))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // ================================================================== Turno
    @Test
    @DisplayName("Turno: findByNombre")
    void turno_buscarPorNombre() {
        assertThat(turnoRepository.findByNombre("Cena")).get()
                .extracting(Turno::getHoraInicio).isEqualTo(LocalTime.of(19, 0));
        assertThat(turnoRepository.findByNombre("Desayuno")).isEmpty();
    }

    // ================================================================== Reserva
    @Test
    @DisplayName("Reserva: findByClienteId devuelve solo las reservas de ese cliente")
    void reserva_porCliente() {
        Reserva deAna = guardarReserva(ana, mesa1, almuerzo, fecha, "CONFIRMADA");
        guardarReserva(luis, mesa2, almuerzo, fecha, "CONFIRMADA");

        assertThat(reservaRepository.findByClienteId(ana.getId())).containsExactly(deAna);
    }

    @Test
    @DisplayName("Reserva: findByFechaReserva devuelve solo las de esa fecha")
    void reserva_porFecha() {
        Reserva hoy = guardarReserva(ana, mesa1, almuerzo, fecha, "CONFIRMADA");
        guardarReserva(ana, mesa1, almuerzo, fecha.plusDays(1), "CONFIRMADA");

        assertThat(reservaRepository.findByFechaReserva(fecha)).containsExactly(hoy);
        assertThat(reservaRepository.findByFechaReserva(fecha.plusDays(30))).isEmpty();
    }

    @Test
    @DisplayName("Reserva: findByMesaIdAndFechaReserva combina mesa y fecha")
    void reserva_porMesaYFecha() {
        Reserva objetivo = guardarReserva(ana, mesa1, almuerzo, fecha, "CONFIRMADA");
        guardarReserva(luis, mesa2, almuerzo, fecha, "CONFIRMADA");
        guardarReserva(luis, mesa1, almuerzo, fecha.plusDays(1), "CONFIRMADA");

        List<Reserva> resultado = reservaRepository.findByMesaIdAndFechaReserva(mesa1.getId(), fecha);

        assertThat(resultado).containsExactly(objetivo);
    }

    @Test
    @DisplayName("Reserva: existsBy...EstadoNot detecta una reserva activa")
    void reserva_existeActiva() {
        guardarReserva(ana, mesa1, almuerzo, fecha, "CONFIRMADA");

        assertThat(reservaRepository.existsByMesaIdAndFechaReservaAndTurnoIdAndEstadoNot(
                mesa1.getId(), fecha, almuerzo.getId(), "CANCELADA")).isTrue();
    }

    @Test
    @DisplayName("Reserva: existsBy...EstadoNot ignora las reservas canceladas")
    void reserva_existeIgnoraCanceladas() {
        guardarReserva(ana, mesa1, almuerzo, fecha, "CANCELADA");

        assertThat(reservaRepository.existsByMesaIdAndFechaReservaAndTurnoIdAndEstadoNot(
                mesa1.getId(), fecha, almuerzo.getId(), "CANCELADA")).isFalse();
    }

    @Test
    @DisplayName("Reserva: existsBy...EstadoNot es falso para otro turno u otra fecha")
    void reserva_existeOtroTurnoOFecha() {
        guardarReserva(ana, mesa1, almuerzo, fecha, "CONFIRMADA");

        assertThat(reservaRepository.existsByMesaIdAndFechaReservaAndTurnoIdAndEstadoNot(
                mesa1.getId(), fecha, cena.getId(), "CANCELADA")).isFalse();
        assertThat(reservaRepository.existsByMesaIdAndFechaReservaAndTurnoIdAndEstadoNot(
                mesa1.getId(), fecha.plusDays(1), almuerzo.getId(), "CANCELADA")).isFalse();
    }

    @Test
    @DisplayName("Reserva: existeReservaParaOtraInstancia excluye la propia reserva")
    void reserva_otraInstancia_excluyeLaPropia() {
        Reserva propia = guardarReserva(ana, mesa1, almuerzo, fecha, "CONFIRMADA");

        assertThat(reservaRepository.existeReservaParaOtraInstancia(
                mesa1.getId(), fecha, almuerzo.getId(), propia.getId())).isFalse();
    }

    @Test
    @DisplayName("Reserva: existeReservaParaOtraInstancia detecta conflicto con otra reserva")
    void reserva_otraInstancia_detectaConflicto() {
        guardarReserva(ana, mesa1, almuerzo, fecha, "CONFIRMADA");
        Reserva consultada = guardarReserva(luis, mesa1, cena, fecha, "CONFIRMADA");

        // Si 'consultada' se moviera al turno de almuerzo, chocaría con la de Ana.
        assertThat(reservaRepository.existeReservaParaOtraInstancia(
                mesa1.getId(), fecha, almuerzo.getId(), consultada.getId())).isTrue();
    }

    @Test
    @DisplayName("Reserva: existeReservaParaOtraInstancia ignora las reservas CANCELADA")
    void reserva_otraInstancia_ignoraCanceladas() {
        guardarReserva(ana, mesa1, almuerzo, fecha, "CANCELADA");
        Reserva consultada = guardarReserva(luis, mesa1, cena, fecha, "CONFIRMADA");

        assertThat(reservaRepository.existeReservaParaOtraInstancia(
                mesa1.getId(), fecha, almuerzo.getId(), consultada.getId())).isFalse();
    }

    @Test
    @DisplayName("Reserva: la restricción única impide duplicar mesa + fecha + turno")
    void reserva_restriccionUnica() {
        guardarReserva(ana, mesa1, almuerzo, fecha, "CONFIRMADA");

        assertThatThrownBy(() -> guardarReserva(luis, mesa1, almuerzo, fecha, "CONFIRMADA"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
