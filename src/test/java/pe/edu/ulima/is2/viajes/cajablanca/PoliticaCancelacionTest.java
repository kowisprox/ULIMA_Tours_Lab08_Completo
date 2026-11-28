package pe.edu.ulima.is2.viajes.cajablanca;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.edu.ulima.is2.viajes.modelo.*;
import pe.edu.ulima.is2.viajes.servicio.PoliticaCancelacion;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PoliticaCancelacionTest {

    private PoliticaCancelacion politica;
    private static final LocalDate FECHA_CANCELACION = LocalDate.of(2026, 6, 1);

    @BeforeEach
    void setUp() {
        politica = new PoliticaCancelacion();
    }

    private Reserva crearReserva(EstadoReserva estado, int diasAntesSalida, boolean conSeguro, CategoriaCliente categoria) {
        Cliente cliente = new Cliente(
                TipoDocumento.DNI, "12345678", "Ana Torres",
                "ana@correo.com", LocalDate.of(1995, 5, 10), categoria
        );
        PaqueteTuristico paquete = new PaqueteTuristico(
                "PKG01", "Cusco", TipoDestino.NACIONAL,
                FECHA_CANCELACION.plusDays(diasAntesSalida), 4, new BigDecimal("500.00"), 10
        );
        Reserva reserva = new Reserva(
                cliente, paquete, 1, conSeguro, new BigDecimal("500.00"), FECHA_CANCELACION.minusDays(5)
        );
        if (estado == EstadoReserva.CONFIRMADA) {
            reserva.confirmar("AUT001");
        } else if (estado == EstadoReserva.CANCELADA) {
            reserva.cancelar();
        }
        return reserva;
    }

    @Test
    @DisplayName("CB01: Camino 1-2-19 | Reserva no confirmada retorna 0%")
    void cb01_reservaNoConfirmada() {
        Reserva reserva = crearReserva(EstadoReserva.PENDIENTE, 10, false, CategoriaCliente.REGULAR);
        assertEquals(0, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }

    @Test
    @DisplayName("CB02: Camino 1-3-4-5-19 | Cancelación después de fecha de salida retorna 0%")
    void cb02_cancelacionPosteriorASalida() {
        Reserva reserva = crearReserva(EstadoReserva.CONFIRMADA, -1, false, CategoriaCliente.REGULAR);
        assertEquals(0, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }

    @Test
    @DisplayName("CB03: Camino 1-3-4-6-7-19 | Con seguro de cancelación retorna 100%")
    void cb03_conSeguroCancelacion() {
        Reserva reserva = crearReserva(EstadoReserva.CONFIRMADA, 5, true, CategoriaCliente.REGULAR);
        assertEquals(100, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }

    @Test
    @DisplayName("CB04: Camino 1-3-4-6-8-9-10-19 | Anticipación >= 30 días retorna 90%")
    void cb04_anticipacionAlta() {
        Reserva reserva = crearReserva(EstadoReserva.CONFIRMADA, 30, false, CategoriaCliente.REGULAR);
        assertEquals(90, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }

    @Test
    @DisplayName("CB05: Camino 1-3-4-6-8-9-11-12-13-19 | Anticipación >= 15 días y VIP retorna 75%")
    void cb05_anticipacionMediaVip() {
        Reserva reserva = crearReserva(EstadoReserva.CONFIRMADA, 15, false, CategoriaCliente.VIP);
        assertEquals(75, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }

    @Test
    @DisplayName("CB06: Camino 1-3-4-6-8-9-11-12-14-19 | Anticipación >= 15 días y no VIP retorna 50%")
    void cb06_anticipacionMediaRegular() {
        Reserva reserva = crearReserva(EstadoReserva.CONFIRMADA, 15, false, CategoriaCliente.REGULAR);
        assertEquals(50, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }

    @Test
    @DisplayName("CB07: Camino 1-3-4-6-8-9-11-15-16-17-19 | Anticipación >= 7 días y no REGULAR retorna 25%")
    void cb07_anticipacionMinimaFrecuente() {
        Reserva reserva = crearReserva(EstadoReserva.CONFIRMADA, 7, false, CategoriaCliente.FRECUENTE);
        assertEquals(25, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }

    @Test
    @DisplayName("CB08: Camino 1-3-4-6-8-9-11-15-16-18-19 | Anticipación >= 7 días y REGULAR retorna 0%")
    void cb08_anticipacionMinimaRegular() {
        Reserva reserva = crearReserva(EstadoReserva.CONFIRMADA, 7, false, CategoriaCliente.REGULAR);
        assertEquals(0, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }

    @Test
    @DisplayName("CB09: Camino 1-3-4-6-8-9-11-15-18-19 | Anticipación < 7 días retorna 0%")
    void cb09_anticipacionMenorMinima() {
        Reserva reserva = crearReserva(EstadoReserva.CONFIRMADA, 6, false, CategoriaCliente.VIP);
        assertEquals(0, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }
}
