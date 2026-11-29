package com.reservas.restaurante.dto;

import com.reservas.restaurante.model.dto.ClienteRequestDTO;
import com.reservas.restaurante.model.dto.MesaRequestDTO;
import com.reservas.restaurante.model.dto.ReservaRequestDTO;
import com.reservas.restaurante.model.dto.TurnoRequestDTO;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Pruebas de las anotaciones de Bean Validation de los DTO de entrada. */
@DisplayName("Validación de DTOs de entrada")
class DtoValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void init() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void close() {
        factory.close();
    }

    private static <T> Set<String> camposInvalidos(T dto) {
        return validator.validate(dto).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    private static String repetir(int n) {
        return "a".repeat(n);
    }

    @Nested
    @DisplayName("ClienteRequestDTO")
    class ClienteRequestDTOTest {

        private ClienteRequestDTO.ClienteRequestDTOBuilder valido() {
            return ClienteRequestDTO.builder().nombre("Ana").apellido("López")
                    .email("ana@mail.com").telefono("7777-0000");
        }

        @Test
        @DisplayName("un cliente completo es válido")
        void valido_ok() {
            assertThat(validator.validate(valido().build())).isEmpty();
        }

        @Test
        @DisplayName("el teléfono es opcional")
        void telefonoOpcional() {
            assertThat(validator.validate(valido().telefono(null).build())).isEmpty();
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("nombre, apellido y email no admiten nulos, vacíos ni espacios")
        void obligatorios(String valor) {
            ClienteRequestDTO dto = valido().nombre(valor).apellido(valor).email(valor).build();

            assertThat(camposInvalidos(dto)).contains("nombre", "apellido", "email");
        }

        @ParameterizedTest
        @ValueSource(strings = {"sin-arroba", "@sin-usuario.com", "dos@@mail.com"})
        @DisplayName("rechaza emails con formato inválido")
        void emailInvalido(String email) {
            assertThat(camposInvalidos(valido().email(email).build())).containsExactly("email");
        }

        @Test
        @DisplayName("respeta los límites de longitud (100/100/150/20)")
        void longitudes() {
            assertThat(validator.validate(valido().nombre(repetir(100)).apellido(repetir(100))
                    .telefono(repetir(20)).build())).isEmpty();

            ClienteRequestDTO dto = valido().nombre(repetir(101)).apellido(repetir(101))
                    .telefono(repetir(21)).email(repetir(150) + "@mail.com").build();

            assertThat(camposInvalidos(dto)).containsExactlyInAnyOrder("nombre", "apellido", "telefono", "email");
        }
    }

    @Nested
    @DisplayName("MesaRequestDTO")
    class MesaRequestDTOTest {

        @Test
        @DisplayName("una mesa completa es válida")
        void valido_ok() {
            assertThat(validator.validate(
                    MesaRequestDTO.builder().numeroMesa(1).capacidad(1).ubicacion("Terraza").build())).isEmpty();
        }

        @Test
        @DisplayName("la ubicación es opcional")
        void ubicacionOpcional() {
            assertThat(validator.validate(MesaRequestDTO.builder().numeroMesa(1).capacidad(2).build())).isEmpty();
        }

        @Test
        @DisplayName("número de mesa y capacidad son obligatorios")
        void obligatorios() {
            assertThat(camposInvalidos(new MesaRequestDTO())).containsExactlyInAnyOrder("numeroMesa", "capacidad");
        }

        @ParameterizedTest
        @ValueSource(ints = {0, -1, -100})
        @DisplayName("número de mesa y capacidad deben ser al menos 1")
        void minimos(int valor) {
            MesaRequestDTO dto = MesaRequestDTO.builder().numeroMesa(valor).capacidad(valor).build();

            assertThat(camposInvalidos(dto)).containsExactlyInAnyOrder("numeroMesa", "capacidad");
        }

        @Test
        @DisplayName("la ubicación no puede superar 50 caracteres")
        void ubicacionLarga() {
            MesaRequestDTO dto = MesaRequestDTO.builder().numeroMesa(1).capacidad(2).ubicacion(repetir(51)).build();

            assertThat(camposInvalidos(dto)).containsExactly("ubicacion");
        }
    }

    @Nested
    @DisplayName("TurnoRequestDTO")
    class TurnoRequestDTOTest {

        @Test
        @DisplayName("un turno completo es válido")
        void valido_ok() {
            TurnoRequestDTO dto = TurnoRequestDTO.builder().nombre("Cena")
                    .horaInicio(LocalTime.of(19, 0)).horaFin(LocalTime.of(22, 0)).build();

            assertThat(validator.validate(dto)).isEmpty();
        }

        @Test
        @DisplayName("nombre, hora de inicio y hora de fin son obligatorios")
        void obligatorios() {
            assertThat(camposInvalidos(new TurnoRequestDTO()))
                    .containsExactlyInAnyOrder("nombre", "horaInicio", "horaFin");
        }

        @Test
        @DisplayName("el nombre no puede superar 50 caracteres")
        void nombreLargo() {
            TurnoRequestDTO dto = TurnoRequestDTO.builder().nombre(repetir(51))
                    .horaInicio(LocalTime.of(19, 0)).horaFin(LocalTime.of(22, 0)).build();

            assertThat(camposInvalidos(dto)).containsExactly("nombre");
        }
    }

    @Nested
    @DisplayName("ReservaRequestDTO")
    class ReservaRequestDTOTest {

        private ReservaRequestDTO.ReservaRequestDTOBuilder valido() {
            return ReservaRequestDTO.builder().fechaReserva(LocalDate.now().plusDays(1))
                    .cantidadPersonas(2).clienteId(1L).mesaId(1L).turnoId(1L);
        }

        @Test
        @DisplayName("una reserva completa es válida")
        void valido_ok() {
            assertThat(validator.validate(valido().build())).isEmpty();
        }

        @Test
        @DisplayName("la fecha de hoy es válida (presente o futura)")
        void fechaHoy() {
            assertThat(validator.validate(valido().fechaReserva(LocalDate.now()).build())).isEmpty();
        }

        @Test
        @DisplayName("una fecha pasada es inválida")
        void fechaPasada() {
            assertThat(camposInvalidos(valido().fechaReserva(LocalDate.now().minusDays(1)).build()))
                    .containsExactly("fechaReserva");
        }

        @Test
        @DisplayName("todos los campos son obligatorios")
        void obligatorios() {
            assertThat(camposInvalidos(new ReservaRequestDTO())).containsExactlyInAnyOrder(
                    "fechaReserva", "cantidadPersonas", "clienteId", "mesaId", "turnoId");
        }

        @ParameterizedTest
        @ValueSource(ints = {0, -3})
        @DisplayName("la cantidad de personas debe ser al menos 1")
        void cantidadMinima(int cantidad) {
            assertThat(camposInvalidos(valido().cantidadPersonas(cantidad).build()))
                    .containsExactly("cantidadPersonas");
        }
    }
}
