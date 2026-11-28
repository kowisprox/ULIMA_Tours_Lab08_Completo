package pe.edu.ulima.is2.viajes.mutacion;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.edu.ulima.is2.viajes.integracion.*;
import pe.edu.ulima.is2.viajes.modelo.*;
import pe.edu.ulima.is2.viajes.repositorio.*;
import pe.edu.ulima.is2.viajes.servicio.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Parte D5 (NO Parte C): aquí SÍ se verifican interacciones para matar dos mutantes void. */
class ReservaServiceMutacionTest {
    private static final LocalDate HOY = LocalDate.of(2026, 11, 27);

    @Test
    @DisplayName("D5-MUT01/MUT02: se persiste paquete y se envía notificación")
    void pruebaQueMataDosMutantesDeMetodoVoid() {
        ClienteRepository clientes = mock(ClienteRepository.class);
        PaqueteRepository paquetes = mock(PaqueteRepository.class);
        ReservaRepository reservas = mock(ReservaRepository.class);
        CalculadoraPrecio calculadora = mock(CalculadoraPrecio.class);
        PoliticaCancelacion politica = mock(PoliticaCancelacion.class);
        PasarelaPago pasarela = mock(PasarelaPago.class);
        Notificador notificador = mock(Notificador.class);
        Clock reloj = Clock.fixed(HOY.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);
        ReservaService servicio = new ReservaService(clientes, paquetes, reservas, calculadora,
                politica, pasarela, notificador, reloj);
        Cliente cliente = new Cliente(TipoDocumento.DNI, "45678912", "Ana Torres", "ana@correo.pe",
                LocalDate.of(1990, 5, 12), CategoriaCliente.FRECUENTE);
        PaqueteTuristico paquete = new PaqueteTuristico("CUS-01", "Cusco", TipoDestino.NACIONAL,
                HOY.plusDays(40), 4, new BigDecimal("1450.00"), 10);
        when(clientes.buscarPorDocumento(TipoDocumento.DNI, "45678912"))
                .thenReturn(Optional.of(cliente));
        when(paquetes.buscarPorCodigo("CUS-01")).thenReturn(Optional.of(paquete));
        when(calculadora.calcular(paquete, 2, CategoriaCliente.FRECUENTE, false))
                .thenReturn(new BigDecimal("2813.00"));
        when(pasarela.cobrar("4111111111111111", new BigDecimal("2813.00")))
                .thenReturn(ResultadoPago.aprobado("AUT123"));
        when(reservas.guardar(any(Reserva.class))).thenAnswer(inv -> {
            Reserva r = inv.getArgument(0);
            r.setId(1L);
            return r;
        });
        Reserva resultado = servicio.reservar(TipoDocumento.DNI, "45678912", "CUS-01", 2,
                false, "4111111111111111");
        assertEquals(EstadoReserva.CONFIRMADA, resultado.getEstado());
        verify(paquetes).guardar(paquete);                 // mata mutante remove guardar(...)
        verify(notificador).enviarConfirmacion(resultado); // mata mutante remove enviarConfirmacion(...)
    }
}
