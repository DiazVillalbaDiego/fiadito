package pe.upc.fiadito.finanzas;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * F6: intereses por pagar después de la fecha pactada y orden de imputación del pago.
 */
public final class Mora {

    private Mora() {
    }

    public record Resultado(int diasMora, BigDecimal interesCompensatorio, BigDecimal interesMoratorio, BigDecimal total) {
    }

    /** Partes del pago: primero mora, luego interés compensatorio y al final capital. */
    public record Imputacion(BigDecimal mora, BigDecimal interes, BigDecimal capital) {
    }

    /**
     * Interés compensatorio en mora: D × [(1+TEd)^dm − 1]
     * Interés moratorio:             D × [(1+TEd_mor)^dm − 1]
     */
    public static Resultado calcular(BigDecimal deuda, double ted, double tedMoratoria,
                                     LocalDate fechaPagoPactada, LocalDate fechaPagoReal) {
        int dm = Math.max(0, Fechas.dias360(fechaPagoPactada, fechaPagoReal));
        BigDecimal compensatorio = Redondeo.monto(BigDecimal.ZERO);
        BigDecimal moratorio = Redondeo.monto(BigDecimal.ZERO);
        if (dm > 0) {
            compensatorio = Redondeo.montoPorFactor(deuda, Math.pow(1 + ted, dm) - 1);
            moratorio = Redondeo.montoPorFactor(deuda, Math.pow(1 + tedMoratoria, dm) - 1);
        }
        BigDecimal total = Redondeo.monto(deuda.add(compensatorio).add(moratorio));
        return new Resultado(dm, compensatorio, moratorio, total);
    }

    /** Reparte un pago en el orden mora → interés compensatorio → capital. */
    public static Imputacion imputar(BigDecimal pago, BigDecimal mora, BigDecimal interes, BigDecimal capital) {
        BigDecimal restante = pago;
        BigDecimal aMora = restante.min(mora);
        restante = restante.subtract(aMora);
        BigDecimal aInteres = restante.min(interes);
        restante = restante.subtract(aInteres);
        BigDecimal aCapital = restante.min(capital);
        return new Imputacion(Redondeo.monto(aMora), Redondeo.monto(aInteres), Redondeo.monto(aCapital));
    }
}
