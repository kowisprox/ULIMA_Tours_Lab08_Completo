package pe.edu.ulima.is2.viajes.reportes;

import pe.edu.ulima.is2.viajes.modelo.EstadoReserva;
import pe.edu.ulima.is2.viajes.modelo.Reserva;
import pe.edu.ulima.is2.viajes.modelo.TipoDestino;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Reporte mensual de ventas. La salida textual es compatible con la versión original. */
public class ReporteVentas {
    private static final double LIMITE_COMISION_PRIMER_TRAMO = 20000.0;
    private static final double LIMITE_COMISION_SEGUNDO_TRAMO = 50000.0;
    private static final double TASA_COMISION_BAJA = 0.01;
    private static final double TASA_COMISION_MEDIA = 0.03;
    private static final double TASA_COMISION_ALTA = 0.05;

    public String generar(List<Reserva> lista, int mes, int anio) {
        String rep = "REPORTE DE VENTAS " + (mes < 10 ? "0" : "") + mes + "/" + anio + "\n";
        rep += "----------------------------------------\n";

        double tn = 0;
        double ti = 0;
        int cn = 0;
        int ci = 0;
        int pn = 0;
        int pi = 0;
        Map<String, Integer> m = new TreeMap<>();

        // Un solo recorrido: evita tres filtros idénticos y mantiene el orden original.
        for (Reserva x : lista) {
            if (correspondeAlMes(x, mes, anio)) {
                if (x.getPaquete().getTipoDestino() == TipoDestino.NACIONAL) {
                    tn += x.getMontoTotal().doubleValue();
                    cn++;
                    pn += x.getPasajeros();
                } else if (x.getPaquete().getTipoDestino() == TipoDestino.INTERNACIONAL) {
                    ti += x.getMontoTotal().doubleValue();
                    ci++;
                    pi += x.getPasajeros();
                }
                m.merge(x.getPaquete().getDestino(), x.getPasajeros(), Integer::sum);
            }
        }

        rep += "Nacional:      " + cn + " reservas, " + pn + " pasajeros, S/ "
                + String.format(Locale.US, "%.2f", tn) + "\n";
        rep += "Internacional: " + ci + " reservas, " + pi + " pasajeros, S/ "
                + String.format(Locale.US, "%.2f", ti) + "\n";
        rep += "TOTAL:         " + (cn + ci) + " reservas, " + (pn + pi) + " pasajeros, S/ "
                + String.format(Locale.US, "%.2f", tn + ti) + "\n";

        double com;
        if (tn + ti > LIMITE_COMISION_SEGUNDO_TRAMO) {
            com = (tn + ti) * TASA_COMISION_ALTA;
        } else if (tn + ti > LIMITE_COMISION_PRIMER_TRAMO) {
            com = (tn + ti) * TASA_COMISION_MEDIA;
        } else {
            com = (tn + ti) * TASA_COMISION_BAJA;
        }
        rep += "Comision vendedores: S/ " + String.format(Locale.US, "%.2f", com) + "\n";

        String top = "-";
        int max = 0;
        for (String k : m.keySet()) {
            if (m.get(k) > max) {
                max = m.get(k);
                top = k;
            }
        }
        rep += "Destino mas vendido: " + top + (max > 0 ? " (" + max + " pasajeros)" : "") + "\n";
        return rep;
    }
    /** Decompose Conditional: encapsula la regla que hace elegible una venta. */
    private boolean correspondeAlMes(Reserva reserva, int mes, int anio) {
        return reserva.getEstado() == EstadoReserva.CONFIRMADA
                && reserva.getFechaReserva().getMonthValue() == mes
                && reserva.getFechaReserva().getYear() == anio;
    }
}
