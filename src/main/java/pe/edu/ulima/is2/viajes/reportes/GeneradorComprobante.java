package pe.edu.ulima.is2.viajes.reportes;

import pe.edu.ulima.is2.viajes.modelo.CategoriaCliente;
import pe.edu.ulima.is2.viajes.modelo.EstadoReserva;
import pe.edu.ulima.is2.viajes.modelo.Reserva;
import pe.edu.ulima.is2.viajes.modelo.TipoDestino;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Genera el texto del comprobante de pago (boleta o factura) de una reserva.
 */
public class GeneradorComprobante {

    private static final int UMBRAL_DOCUMENTO_BOLETA = 700;
    private static final double FACTOR_IGV = 1.18;

    private int correlativoBoletas = 1;  // correlativo de boletas
    private int correlativoFacturas = 1; // correlativo de facturas

    // Genera el comprobante
    /** Interfaz compatible con la aplicación y las pruebas de caracterización existentes. */
    public String generar(Reserva r, String tipo, String ruc, String razonSocial, String direccion,
                          boolean detalle, LocalDate fecha) {
        return generar(r, new DatosEmision(tipo, ruc, razonSocial, direccion, detalle, fecha));
    }

    /** Agrupa los seis parámetros de emisión en un único objeto inmutable. */
    public record DatosEmision(String tipo, String ruc, String razonSocial, String direccion,
                              boolean detalle, LocalDate fecha) { }

    /** Nueva entrada de diseño: dos parámetros en lugar de siete. */
    public String generar(Reserva r, DatosEmision datos) {
        String tipo = datos.tipo();
        String ruc = datos.ruc();
        String razonSocial = datos.razonSocial();
        String direccion = datos.direccion();
        boolean detalle = datos.detalle();
        LocalDate fecha = datos.fecha();
        String s = "";
        // obtener el total
        double t = r.getMontoTotal().doubleValue();
        if (r.getEstado() == EstadoReserva.CANCELADA) {
            throw new IllegalStateException("No se emite comprobante de una reserva cancelada");
        }
        if (tipo.equals("BOLETA")) {
            // cabecera
            s += "========================================\n";
            s += "       AGENCIA DE VIAJES ULIMA TOURS\n";
            s += "            RUC 20123456789\n";
            s += "========================================\n";
            s += "BOLETA DE VENTA ELECTRONICA B001-" + String.format("%06d", correlativoBoletas) + "\n";
            correlativoBoletas++;
            s += "Fecha de emision: " + (fecha.getDayOfMonth() < 10 ? "0" : "") + fecha.getDayOfMonth() + "/"
                    + (fecha.getMonthValue() < 10 ? "0" : "") + fecha.getMonthValue() + "/" + fecha.getYear() + "\n";
            s += "Cliente: " + r.getCliente().getNombres() + "\n";
            // si el monto supera 700 se debe mostrar el documento del cliente
            if (t > UMBRAL_DOCUMENTO_BOLETA) {
                s += "Documento: " + r.getCliente().getTipoDocumento() + " "
                        + r.getCliente().getNumeroDocumento() + "\n";
            }
            s += "----------------------------------------\n";
            if (detalle) {
                s += descripcionDetalle(r);
            }
            s += "TOTAL: S/ " + String.format(Locale.US, "%.2f", t) + "\n";
        } else if (tipo.equals("FACTURA")) {
            // validar ruc
            if (ruc == null || ruc.length() != 11 || !(ruc.startsWith("10") || ruc.startsWith("20"))) {
                throw new IllegalArgumentException("RUC invalido");
            }
            if (razonSocial == null || razonSocial.trim().isEmpty()) {
                throw new IllegalArgumentException("La razon social es obligatoria");
            }
            // cabecera
            s += "========================================\n";
            s += "       AGENCIA DE VIAJES ULIMA TOURS\n";
            s += "            RUC 20123456789\n";
            s += "========================================\n";
            s += "FACTURA ELECTRONICA F001-" + String.format("%06d", correlativoFacturas) + "\n";
            correlativoFacturas++;
            s += "Fecha de emision: " + (fecha.getDayOfMonth() < 10 ? "0" : "") + fecha.getDayOfMonth() + "/"
                    + (fecha.getMonthValue() < 10 ? "0" : "") + fecha.getMonthValue() + "/" + fecha.getYear() + "\n";
            s += "Senor(es): " + razonSocial.trim() + "\n";
            s += "RUC: " + ruc + "\n";
            if (direccion != null && !direccion.trim().isEmpty()) {
                s += "Direccion: " + direccion.trim() + "\n";
            }
            s += "----------------------------------------\n";
            if (detalle) {
                s += descripcionDetalle(r);
            }
            // los paquetes internacionales son exportacion de servicios y no pagan IGV
            if (r.getPaquete().getTipoDestino() == TipoDestino.INTERNACIONAL) {
                s += "OP. EXONERADA: S/ " + String.format(Locale.US, "%.2f", t) + "\n";
                s += "IGV (18%): S/ " + String.format(Locale.US, "%.2f", 0.0) + "\n";
            } else {
                double b = t / FACTOR_IGV;
                double i = t - b;
                s += "OP. GRAVADA: S/ " + String.format(Locale.US, "%.2f", b) + "\n";
                s += "IGV (18%): S/ " + String.format(Locale.US, "%.2f", i) + "\n";
            }
            s += "TOTAL: S/ " + String.format(Locale.US, "%.2f", t) + "\n";
        } else {
            throw new IllegalArgumentException("Tipo de comprobante desconocido: " + tipo);
        }
        // pie
        s += "========================================\n";
        if (r.getCliente().getCategoria() == CategoriaCliente.VIP) {
            s += "Gracias por ser cliente VIP!\n";
        } else if (r.getCliente().getCategoria() == CategoriaCliente.FRECUENTE) {
            s += "Gracias por viajar nuevamente con nosotros\n";
        } else {
            s += "Gracias por su preferencia\n";
        }
        return s;
    }


    /** Se reutiliza en boletas y facturas sin alterar el texto emitido. */
    private String descripcionDetalle(Reserva r) {
        String s = "";
                // detalle del paquete
                s += "Paquete: " + r.getPaquete().getCodigo() + " - " + r.getPaquete().getDestino() + "\n";
                s += "Salida: " + (r.getPaquete().getFechaSalida().getDayOfMonth() < 10 ? "0" : "")
                        + r.getPaquete().getFechaSalida().getDayOfMonth() + "/"
                        + (r.getPaquete().getFechaSalida().getMonthValue() < 10 ? "0" : "")
                        + r.getPaquete().getFechaSalida().getMonthValue() + "/"
                        + r.getPaquete().getFechaSalida().getYear() + " (" + r.getPaquete().getDuracionDias()
                        + " dias)\n";
                s += "Pasajeros: " + r.getPasajeros() + " x S/ "
                        + String.format(Locale.US, "%.2f", r.getPaquete().getPrecioPorPersona().doubleValue()) + "\n";
                if (r.isSeguroCancelacion()) {
                    s += "Incluye seguro de cancelacion\n";
                }
                s += "----------------------------------------\n";
                    return s;
    }
}
