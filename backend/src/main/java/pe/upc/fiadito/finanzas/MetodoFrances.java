package pe.upc.fiadito.finanzas;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * F4 y F5: capitaliza la deuda durante la gracia total y arma el cronograma con el método
 * francés vencido simple ordinario (cuotas iguales cada 30 días).
 */
public final class MetodoFrances {

    private MetodoFrances() {
    }

    /** Una fila del cronograma de pagos. */
    public record Fila(int numero, LocalDate fecha, int diasDesdeCompra, BigDecimal saldoInicial,
                       BigDecimal interes, BigDecimal amortizacion, BigDecimal cuota, BigDecimal saldoFinal) {
    }

    /** Resultado completo de una venta en cuotas. */
    public record Resultado(int diasGracia, BigDecimal capitalCapitalizado, double tem, BigDecimal cuota,
                            List<Fila> cronograma, double tcea) {
    }

    /** F4: C' = C × (1 + TEd)^días de gracia */
    public static BigDecimal capitalizarGracia(BigDecimal monto, double ted, int diasGracia) {
        if (diasGracia <= 0) {
            return Redondeo.monto(monto);
        }
        return Redondeo.montoPorFactor(monto, Math.pow(1 + ted, diasGracia));
    }

    /** F5: R = C' × TEM / (1 − (1 + TEM)^−n) */
    public static BigDecimal cuota(BigDecimal capital, double tem, int n) {
        double factor = tem / (1 - Math.pow(1 + tem, -n));
        return Redondeo.montoPorFactor(capital, factor);
    }

    /**
     * Calcula la venta en cuotas: gracia desde la compra hasta la fecha de pago del ciclo,
     * y la primera cuota un mes después de esa fecha.
     */
    public static Resultado calcular(BigDecimal monto, double ted, int n, LocalDate fechaCompra, LocalDate fechaPagoCiclo) {
        if (n < 1) {
            throw new IllegalArgumentException("El número de cuotas debe ser al menos 1");
        }
        int diasGracia = Fechas.dias360(fechaCompra, fechaPagoCiclo);
        double tem = Tasas.mensualDesdeDiaria(ted);
        BigDecimal capital = capitalizarGracia(monto, ted, diasGracia);
        BigDecimal cuota = cuota(capital, tem, n);

        List<Fila> filas = new ArrayList<>();
        BigDecimal saldo = capital;
        for (int k = 1; k <= n; k++) {
            BigDecimal interes = Redondeo.montoPorFactor(saldo, tem);
            BigDecimal amortizacion;
            BigDecimal cuotaK;
            if (k == n) {
                amortizacion = saldo;
                cuotaK = amortizacion.add(interes);
            } else {
                amortizacion = cuota.subtract(interes);
                cuotaK = cuota;
            }
            BigDecimal saldoFinal = saldo.subtract(amortizacion);
            filas.add(new Fila(k, fechaPagoCiclo.plusMonths(k), diasGracia + 30 * k,
                    saldo, interes, amortizacion, cuotaK, saldoFinal));
            saldo = saldoFinal;
        }

        List<Tcea.Flujo> flujos = new ArrayList<>();
        flujos.add(new Tcea.Flujo(0, monto.negate()));
        for (Fila fila : filas) {
            flujos.add(new Tcea.Flujo(fila.diasDesdeCompra(), fila.cuota()));
        }
        return new Resultado(diasGracia, capital, tem, cuota, filas, Tcea.calcular(flujos));
    }
}
