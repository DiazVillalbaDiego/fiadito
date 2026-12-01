package pe.upc.fiadito.finanzas;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * F3: interés compuesto de una compra a fin de mes, desde la fecha de compra hasta la fecha de pago.
 */
public final class InteresFinDeMes {

    private InteresFinDeMes() {
    }

    /** I = C × [(1 + TEd)^d − 1] */
    public static BigDecimal interes(BigDecimal monto, double ted, int dias) {
        if (dias <= 0) {
            return Redondeo.monto(BigDecimal.ZERO);
        }
        return Redondeo.montoPorFactor(monto, Math.pow(1 + ted, dias) - 1);
    }

    public static BigDecimal interes(BigDecimal monto, double ted, LocalDate fechaCompra, LocalDate fechaPago) {
        return interes(monto, ted, Fechas.dias360(fechaCompra, fechaPago));
    }
}
