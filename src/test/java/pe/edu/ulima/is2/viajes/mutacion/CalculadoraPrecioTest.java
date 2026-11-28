package pe.edu.ulima.is2.viajes.mutacion;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pe.edu.ulima.is2.viajes.modelo.CategoriaCliente;
import pe.edu.ulima.is2.viajes.modelo.PaqueteTuristico;
import pe.edu.ulima.is2.viajes.modelo.TipoDestino;
import pe.edu.ulima.is2.viajes.servicio.CalculadoraPrecio;

import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

/** Parte D: aserciones exactas + fronteras. Sustituye las aserciones débiles de la suite heredada. */
class CalculadoraPrecioTest {
    private final CalculadoraPrecio calculadora = new CalculadoraPrecio();

    private PaqueteTuristico paquete(TipoDestino destino, String salida, String precio) {
        return new PaqueteTuristico("P-01", "Destino", destino, LocalDate.parse(salida),
                5, new BigDecimal(precio), 30);
    }

    @ParameterizedTest(name = "PRECIO-{index}: {0} pax, {1}, {2}, seguro={3}, {4}, espera {5}")
    @CsvSource({
            // P1 y P2: cantidad mínima y cálculo base
            "1, REGULAR, NACIONAL, false, 2027-05-10, 1000.00",
            "2, REGULAR, NACIONAL, false, 2027-01-10, 2300.00",
            "3, FRECUENTE, NACIONAL, false, 2027-02-10, 3346.50",
            // P3: meses de temporada alta y adyacentes
            "1, REGULAR, NACIONAL, false, 2027-02-10, 1150.00",
            "1, REGULAR, NACIONAL, false, 2027-07-10, 1150.00",
            "1, REGULAR, NACIONAL, false, 2027-12-10, 1150.00",
            "1, REGULAR, NACIONAL, false, 2027-03-10, 1000.00",
            "1, REGULAR, NACIONAL, false, 2027-08-10, 1000.00",
            "1, REGULAR, NACIONAL, false, 2027-11-10, 1000.00",
            // P4: justo antes, en y después de cada umbral 4 y 8
            "3, REGULAR, NACIONAL, false, 2027-05-10, 3000.00",
            "4, REGULAR, NACIONAL, false, 2027-05-10, 3800.00",
            "5, REGULAR, NACIONAL, false, 2027-05-10, 4750.00",
            "7, REGULAR, NACIONAL, false, 2027-05-10, 6650.00",
            "8, REGULAR, NACIONAL, false, 2027-05-10, 7200.00",
            "9, REGULAR, NACIONAL, false, 2027-05-10, 8100.00",
            // P5, P6: categorías, descuentos acumulados y tope 15%
            "1, FRECUENTE, NACIONAL, false, 2027-05-10, 970.00",
            "1, VIP, NACIONAL, false, 2027-05-10, 930.00",
            "4, FRECUENTE, NACIONAL, false, 2027-05-10, 3680.00",
            "7, FRECUENTE, NACIONAL, false, 2027-05-10, 6440.00",
            "7, VIP, NACIONAL, false, 2027-07-10, 7084.00",
            "8, FRECUENTE, NACIONAL, false, 2027-01-10, 8004.00",
            "8, VIP, NACIONAL, false, 2027-05-10, 6800.00",
            "8, VIP, NACIONAL, false, 2027-12-10, 7820.00",
            "20, REGULAR, NACIONAL, false, 2027-05-10, 18000.00",
            // P7: seguro al final, nacional y extranjero
            "1, REGULAR, NACIONAL, true, 2027-05-10, 1035.00",
            "1, REGULAR, INTERNACIONAL, true, 2027-05-10, 1060.00",
            "5, FRECUENTE, NACIONAL, true, 2027-05-10, 4775.00",
            "10, VIP, INTERNACIONAL, true, 2027-07-10, 10375.00",
            "4, VIP, NACIONAL, false, 2027-01-10, 4048.00"
    })
    @DisplayName("D-P1–P7: salidas exactas con límites, descuentos y seguros")
    void precioExacto(int pasajeros, CategoriaCliente categoria, TipoDestino destino, boolean seguro,
                      String fecha, String esperado) {
        BigDecimal real = calculadora.calcular(paquete(destino, fecha, "1000.00"), pasajeros, categoria, seguro);
        assertEquals(new BigDecimal(esperado), real);
    }

    @ParameterizedTest(name = "D-LIM-{index}: cantidad inválida {0}")
    @CsvSource({"-1", "0", "21", "22"})
    @DisplayName("P1: cantidades fuera del rango 1..20 se rechazan")
    void pasajerosInvalidos(int pasajeros) {
        assertThrows(IllegalArgumentException.class, () -> calculadora.calcular(
                paquete(TipoDestino.NACIONAL, "2027-05-10", "1000.00"),
                pasajeros, CategoriaCliente.REGULAR, false));
    }

    @Test @DisplayName("P8: redondeo HALF_UP a dos decimales")
    void redondeo() {
        BigDecimal total = calculadora.calcular(
                paquete(TipoDestino.NACIONAL, "2027-05-10", "100.05"), 1, CategoriaCliente.VIP, false);
        // 100.05 x 0.93 = 93.0465 => 93.05
        assertEquals(new BigDecimal("93.05"), total);
    }

    @Test @DisplayName("P7/P8: seguro se suma después del descuento")
    void seguroNoRecibeDescuento() {
        BigDecimal sin = calculadora.calcular(
                paquete(TipoDestino.INTERNACIONAL, "2027-05-10", "1000.00"), 8, CategoriaCliente.VIP, false);
        BigDecimal con = calculadora.calcular(
                paquete(TipoDestino.INTERNACIONAL, "2027-05-10", "1000.00"), 8, CategoriaCliente.VIP, true);
        assertEquals(new BigDecimal("480.00"), con.subtract(sin));
    }
}
