package pe.upc.fiadito.finanzas;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Reglas de redondeo del Anexo A: montos con 2 decimales y tasas con al menos 7 (se usan 9).
 */
public final class Redondeo {

    public static final int DECIMALES_MONTO = 2;
    public static final int DECIMALES_TASA = 9;

    private Redondeo() {
    }

    public static BigDecimal monto(BigDecimal valor) {
        return valor.setScale(DECIMALES_MONTO, RoundingMode.HALF_UP);
    }

    public static BigDecimal monto(double valor) {
        return monto(BigDecimal.valueOf(valor));
    }

    public static BigDecimal tasa(double valor) {
        return BigDecimal.valueOf(valor).setScale(DECIMALES_TASA, RoundingMode.HALF_UP);
    }

    /** Multiplica un monto por un factor (por ejemplo (1+TEd)^d − 1) y redondea a 2 decimales. */
    public static BigDecimal montoPorFactor(BigDecimal monto, double factor) {
        return monto(monto.multiply(BigDecimal.valueOf(factor)));
    }
}
