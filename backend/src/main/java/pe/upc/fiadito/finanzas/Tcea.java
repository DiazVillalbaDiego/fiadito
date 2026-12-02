package pe.upc.fiadito.finanzas;

import java.math.BigDecimal;
import java.util.List;

/**
 * F7: TCEA. Busca por bisección la tasa diaria que hace cero el valor presente de los flujos
 * (C = Σ R_k / (1+TIRd)^d_k) y la lleva a 360 días: TCEA = (1+TIRd)^360 − 1.
 */
public final class Tcea {

    private static final double ERROR = 1e-12;
    private static final int MAX_ITERACIONES = 200;

    private Tcea() {
    }

    /** Flujo de dinero: días desde el inicio y monto (negativo = lo que se presta, positivo = lo que se cobra). */
    public record Flujo(int dias, BigDecimal monto) {
    }

    public static double valorPresente(List<Flujo> flujos, double tasaDiaria) {
        double suma = 0;
        for (Flujo f : flujos) {
            suma += f.monto().doubleValue() / Math.pow(1 + tasaDiaria, f.dias());
        }
        return suma;
    }

    /** Tasa diaria (TIRd) por bisección entre 0% y 5% diario. */
    public static double tirDiaria(List<Flujo> flujos) {
        double min = 0;
        double max = 0.05;
        double medio = 0;
        for (int i = 0; i < MAX_ITERACIONES; i++) {
            medio = (min + max) / 2;
            double f = valorPresente(flujos, medio);
            if (Math.abs(f) < ERROR) {
                break;
            }
            if (f > 0) {
                min = medio;
            } else {
                max = medio;
            }
        }
        return medio;
    }

    public static double calcular(List<Flujo> flujos) {
        return Math.pow(1 + tirDiaria(flujos), 360) - 1;
    }
}
