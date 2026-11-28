package pe.edu.ulima.is2.viajes.mocks;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.ulima.is2.viajes.integracion.Notificador;
import pe.edu.ulima.is2.viajes.integracion.PasarelaPago;
import pe.edu.ulima.is2.viajes.integracion.ResultadoPago;
import pe.edu.ulima.is2.viajes.modelo.*;
import pe.edu.ulima.is2.viajes.repositorio.*;
import pe.edu.ulima.is2.viajes.servicio.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Parte C: stubs solamente (sin verify, never, ArgumentCaptor ni InOrder). */
@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {
    private static final LocalDate HOY = LocalDate.of(2026, 11, 27);
    private static final String TARJETA = "4111111111111111";

    @Mock private ClienteRepository clienteRepository;
    @Mock private PaqueteRepository paqueteRepository;
    @Mock private ReservaRepository reservaRepository;
    @Mock private CalculadoraPrecio calculadoraPrecio;
    @Mock private PoliticaCancelacion politicaCancelacion;
    @Mock private PasarelaPago pasarelaPago;
    @Mock private Notificador notificador;

    private ReservaService service;
    private Cliente cliente;
    private PaqueteTuristico paquete;

    @BeforeEach
    void setUp() {
        Clock reloj = Clock.fixed(HOY.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);
        service = new ReservaService(clienteRepository, paqueteRepository, reservaRepository,
                calculadoraPrecio, politicaCancelacion, pasarelaPago, notificador, reloj);
        cliente = new Cliente(TipoDocumento.DNI, "45678912", "Ana Torres", "ana@correo.pe",
                LocalDate.of(1990, 5, 12), CategoriaCliente.FRECUENTE);
        paquete = new PaqueteTuristico("CUS-01", "Cusco", TipoDestino.NACIONAL,
                HOY.plusDays(40), 4, new BigDecimal("1450.00"), 10);
    }

    private void clienteExiste() {
        when(clienteRepository.buscarPorDocumento(TipoDocumento.DNI, "45678912"))
                .thenReturn(Optional.of(cliente));
    }

    private void clienteYPaqueteExisten() {
        clienteExiste();
        when(paqueteRepository.buscarPorCodigo("CUS-01")).thenReturn(Optional.of(paquete));
    }

    private void monto(BigDecimal calculado, int pasajeros, boolean seguro) {
        when(calculadoraPrecio.calcular(paquete, pasajeros, CategoriaCliente.FRECUENTE, seguro))
                .thenReturn(calculado);
    }

    private void pagoAprobado(BigDecimal calculado) {
        when(pasarelaPago.cobrar(TARJETA, calculado)).thenReturn(ResultadoPago.aprobado("AUT123"));
    }

    private void persistirReservaConId(long id) {
        when(reservaRepository.guardar(any(Reserva.class))).thenAnswer(inv -> {
            Reserva r = inv.getArgument(0);
            r.setId(id);
            return r;
        });
    }

    private Reserva confirmadaParaCancelar() {
        paquete.reservarCupos(2); // Estado previo observable: 8 cupos
        Reserva r = new Reserva(cliente, paquete, 2, true, new BigDecimal("2813.00"), HOY.minusDays(3));
        r.setId(51L);
        r.confirmar("AUT123");
        return r;
    }

    @Test @DisplayName("MK01 RN5/RN7: aprobación, id asignado, fecha y descuento de cupos")
    void mk01_reservaExitosa() {
        clienteYPaqueteExisten();
        monto(new BigDecimal("2813.00"), 2, false);
        pagoAprobado(new BigDecimal("2813.00"));
        persistirReservaConId(1L);
        Reserva r = service.reservar(TipoDocumento.DNI, "45678912", "CUS-01", 2, false, TARJETA);
        assertEquals(1L, r.getId());
        assertEquals(EstadoReserva.CONFIRMADA, r.getEstado());
        assertEquals("AUT123", r.getCodigoAutorizacion());
        assertEquals(new BigDecimal("2813.00"), r.getMontoTotal());
        assertEquals(HOY, r.getFechaReserva());
        assertEquals(8, paquete.getCuposDisponibles());
        assertFalse(r.isSeguroCancelacion());
    }

    @Test @DisplayName("MK02 RN1: cliente inexistente rechaza reserva")
    void mk02_clienteInexistente() {
        when(clienteRepository.buscarPorDocumento(TipoDocumento.DNI, "45678912"))
                .thenReturn(Optional.empty());
        assertThrows(ReservaException.class, () -> service.reservar(
                TipoDocumento.DNI, "45678912", "CUS-01", 2, false, TARJETA));
        assertEquals(10, paquete.getCuposDisponibles());
    }

    @Test @DisplayName("MK03 RN2: paquete inexistente rechaza reserva")
    void mk03_paqueteInexistente() {
        clienteExiste();
        when(paqueteRepository.buscarPorCodigo("CUS-01")).thenReturn(Optional.empty());
        ReservaException ex = assertThrows(ReservaException.class, () -> service.reservar(
                TipoDocumento.DNI, "45678912", "CUS-01", 2, false, TARJETA));
        assertTrue(ex.getMessage().contains("CUS-01"));
    }

    @Test @DisplayName("MK04 RN3: salida hoy no admite reservas")
    void mk04_salidaNoPosterior() {
        clienteExiste();
        paquete = new PaqueteTuristico("CUS-01", "Cusco", TipoDestino.NACIONAL,
                HOY, 4, new BigDecimal("1450.00"), 10);
        when(paqueteRepository.buscarPorCodigo("CUS-01")).thenReturn(Optional.of(paquete));
        assertThrows(ReservaException.class, () -> service.reservar(
                TipoDocumento.DNI, "45678912", "CUS-01", 2, false, TARJETA));
        assertEquals(10, paquete.getCuposDisponibles());
    }

    @Test @DisplayName("MK05 RN4: cupos insuficientes sin descontar inventario")
    void mk05_cuposInsuficientes() {
        clienteYPaqueteExisten();
        assertThrows(ReservaException.class, () -> service.reservar(
                TipoDocumento.DNI, "45678912", "CUS-01", 11, false, TARJETA));
        assertEquals(10, paquete.getCuposDisponibles());
    }

    @Test @DisplayName("MK06 RN6: rechazo de pago conserva cupos y motivo")
    void mk06_rechazoPago() {
        clienteYPaqueteExisten();
        monto(new BigDecimal("2813.00"), 2, false);
        when(pasarelaPago.cobrar(eq(TARJETA), any(BigDecimal.class)))
                .thenReturn(ResultadoPago.rechazado("Fondos insuficientes"));
        PagoRechazadoException ex = assertThrows(PagoRechazadoException.class,
                () -> service.reservar(TipoDocumento.DNI, "45678912", "CUS-01", 2, false, TARJETA));
        assertTrue(ex.getMessage().contains("Fondos insuficientes"));
        assertEquals(10, paquete.getCuposDisponibles());
    }

    @Test @DisplayName("MK07 RN5/RN7: se conserva el seguro y el objeto del repositorio")
    void mk07_reservaConSeguroYObjetoGuardado() {
        clienteYPaqueteExisten();
        monto(new BigDecimal("2883.00"), 2, true);
        pagoAprobado(new BigDecimal("2883.00"));
        persistirReservaConId(31L);
        Reserva r = service.reservar(TipoDocumento.DNI, "45678912", "CUS-01", 2, true, TARJETA);
        assertEquals(31L, r.getId());
        assertEquals(new BigDecimal("2883.00"), r.getMontoTotal());
        assertTrue(r.isSeguroCancelacion());
        assertEquals(8, paquete.getCuposDisponibles());
    }

    @Test @DisplayName("MK08 RN8: fallo del notificador no revierte reserva confirmada")
    void mk08_notificacionFallidaNoRevierteReserva() {
        clienteYPaqueteExisten();
        monto(new BigDecimal("2813.00"), 2, false);
        pagoAprobado(new BigDecimal("2813.00"));
        persistirReservaConId(32L);
        doThrow(new RuntimeException("SMTP no disponible"))
                .when(notificador).enviarConfirmacion(any(Reserva.class));
        Reserva r = service.reservar(TipoDocumento.DNI, "45678912", "CUS-01", 2, false, TARJETA);
        assertEquals(EstadoReserva.CONFIRMADA, r.getEstado());
        assertEquals(32L, r.getId());
        assertEquals(8, paquete.getCuposDisponibles());
    }

    @Test @DisplayName("MK09 RN9: no se puede cancelar una reserva inexistente")
    void mk09_cancelacionInexistente() {
        when(reservaRepository.buscarPorId(51L)).thenReturn(Optional.empty());
        assertThrows(ReservaException.class, () -> service.cancelar(51L));
    }

    @Test @DisplayName("MK10 RN9: no se puede cancelar una reserva pendiente")
    void mk10_cancelacionNoConfirmada() {
        Reserva r = new Reserva(cliente, paquete, 2, false, new BigDecimal("2813.00"), HOY);
        when(reservaRepository.buscarPorId(51L)).thenReturn(Optional.of(r));
        assertThrows(ReservaException.class, () -> service.cancelar(51L));
        assertEquals(EstadoReserva.PENDIENTE, r.getEstado());
        assertEquals(10, paquete.getCuposDisponibles());
    }

    @Test @DisplayName("MK11 RN10/RN11/RN13: reembolso positivo, redondeo y liberación")
    void mk11_cancelarYReembolsar() {
        Reserva r = confirmadaParaCancelar();
        when(reservaRepository.buscarPorId(51L)).thenReturn(Optional.of(r));
        when(politicaCancelacion.porcentajeReembolso(r, HOY)).thenReturn(25);
        when(pasarelaPago.reembolsar("AUT123", new BigDecimal("703.25")))
                .thenReturn(ResultadoPago.aprobado("REEMB51"));
        when(reservaRepository.guardar(r)).thenReturn(r);
        assertEquals(new BigDecimal("703.25"), service.cancelar(51L));
        assertEquals(EstadoReserva.CANCELADA, r.getEstado());
        assertEquals(10, paquete.getCuposDisponibles());
    }

    @Test @DisplayName("MK12 RN12: reembolso rechazado preserva reserva y cupos")
    void mk12_reembolsoRechazado() {
        Reserva r = confirmadaParaCancelar();
        when(reservaRepository.buscarPorId(51L)).thenReturn(Optional.of(r));
        when(politicaCancelacion.porcentajeReembolso(r, HOY)).thenReturn(50);
        when(pasarelaPago.reembolsar("AUT123", new BigDecimal("1406.50")))
                .thenReturn(ResultadoPago.rechazado("Sistema externo fuera de servicio"));
        PagoRechazadoException ex = assertThrows(PagoRechazadoException.class, () -> service.cancelar(51L));
        assertTrue(ex.getMessage().contains("Sistema externo"));
        assertEquals(EstadoReserva.CONFIRMADA, r.getEstado());
        assertEquals(8, paquete.getCuposDisponibles());
    }

    @Test @DisplayName("MK13 RN13: notificación fallida tampoco revierte cancelación")
    void mk13_notificacionCancelacionFalla() {
        Reserva r = confirmadaParaCancelar();
        when(reservaRepository.buscarPorId(51L)).thenReturn(Optional.of(r));
        when(politicaCancelacion.porcentajeReembolso(r, HOY)).thenReturn(100);
        when(pasarelaPago.reembolsar("AUT123", new BigDecimal("2813.00")))
                .thenReturn(ResultadoPago.aprobado("REEM51"));
        when(reservaRepository.guardar(r)).thenReturn(r);
        doThrow(new IllegalStateException("Correo indisponible"))
                .when(notificador).enviarCancelacion(eq(r), eq(new BigDecimal("2813.00")));
        assertEquals(new BigDecimal("2813.00"), service.cancelar(51L));
        assertEquals(EstadoReserva.CANCELADA, r.getEstado());
        assertEquals(10, paquete.getCuposDisponibles());
    }

    @Test @DisplayName("MK14: el error del cálculo se propaga sin tocar los cupos")
    void mk14_calculadoraFalla() {
        clienteYPaqueteExisten();
        when(calculadoraPrecio.calcular(paquete, 2, CategoriaCliente.FRECUENTE, false))
                .thenThrow(new IllegalArgumentException("Cálculo inválido"));
        assertThrows(IllegalArgumentException.class, () -> service.reservar(
                TipoDocumento.DNI, "45678912", "CUS-01", 2, false, TARJETA));
        assertEquals(10, paquete.getCuposDisponibles());
    }

    @Test @Tag("defecto")
    @DisplayName("DEF-02 / MK15 RN11: reembolso cero no debe consultar pasarela")
    void mk15_reembolsoCeroNoDebeConsultarPasarela() {
        Reserva r = confirmadaParaCancelar();
        when(reservaRepository.buscarPorId(51L)).thenReturn(Optional.of(r));
        when(politicaCancelacion.porcentajeReembolso(r, HOY)).thenReturn(0);
        // Sin programar pasarela: si se invoca erróneamente, su resultado será null y la prueba fallará.
        assertEquals(new BigDecimal("0.00"), service.cancelar(51L));
        assertEquals(EstadoReserva.CANCELADA, r.getEstado());
        assertEquals(10, paquete.getCuposDisponibles());
    }
}
