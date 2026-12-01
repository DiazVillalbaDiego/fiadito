package pe.upc.fiadito.finanzas;

import java.math.BigDecimal;

/**
 * F1 y F2: convierte cualquier tasa pactada (nominal o efectiva) a una tasa efectiva
 * del plazo que se necesite, con año de 360 días.
 */
public final class Tasas {

    private Tasas() {
    }

    /**
     * Tasa efectiva equivalente para un plazo de "diasDestino" días.
     * F1 (nominal): TEP = (1 + TN/m)^n − 1, con m = días del periodo / días de capitalización
     * y n = días destino / días de capitalización.
     * F2 (efectiva): TE2 = (1 + TE1)^(d2/d1) − 1.
     */
    public static double efectivaEquivalente(TasaPactada tasa, int diasDestino) {
        double valor = tasa.valor().doubleValue();
        if (tasa.tipo() == TasaPactada.TipoTasa.NOMINAL) {
            double m = (double) tasa.periodo().dias() / tasa.capitalizacion().dias();
            double n = (double) diasDestino / tasa.capitalizacion().dias();
            return Math.pow(1 + valor / m, n) - 1;
        }
        return Math.pow(1 + valor, (double) diasDestino / tasa.periodo().dias()) - 1;
    }

    /** Tasa efectiva diaria (TEd). */
    public static double diaria(TasaPactada tasa) {
        return efectivaEquivalente(tasa, 1);
    }

    /** Tasa efectiva de un mes de 30 días (TEM) a partir de la diaria. */
    public static double mensualDesdeDiaria(double ted) {
        return Math.pow(1 + ted, 30) - 1;
    }

    /** Tasa efectiva anual (TEA), la que se compara con el tope del BCRP. */
    public static double anual(TasaPactada tasa) {
        return efectivaEquivalente(tasa, 360);
    }

    /** Valida que la tasa compensatoria no pase el tope del BCRP (expresado como TEA). */
    public static boolean dentroDelTope(TasaPactada tasa, BigDecimal topeTea) {
        return Redondeo.tasa(anual(tasa)).compareTo(topeTea) <= 0;
    }

    /** Valida que la tasa moratoria no pase el factor (15%) del tope compensatorio. */
    public static boolean moratoriaDentroDelTope(TasaPactada tasaMoratoria, BigDecimal topeTea, BigDecimal factor) {
        BigDecimal topeMoratorio = topeTea.multiply(factor);
        return Redondeo.tasa(anual(tasaMoratoria)).compareTo(topeMoratorio) <= 0;
    }
}
