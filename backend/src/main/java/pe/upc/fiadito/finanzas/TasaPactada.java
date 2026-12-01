package pe.upc.fiadito.finanzas;

import java.math.BigDecimal;

/**
 * Tasa que pacta el cliente: nominal o efectiva, su valor (0.30 = 30%), su periodo
 * y, solo si es nominal, cada cuánto se capitaliza.
 */
public record TasaPactada(TipoTasa tipo, BigDecimal valor, Periodo periodo, Periodo capitalizacion) {

    public enum TipoTasa { NOMINAL, EFECTIVA }

    public TasaPactada {
        if (tipo == null || valor == null || periodo == null) {
            throw new IllegalArgumentException("La tasa debe tener tipo, valor y periodo");
        }
        if (valor.signum() <= 0) {
            throw new IllegalArgumentException("La tasa debe ser mayor que cero");
        }
        if (tipo == TipoTasa.NOMINAL) {
            if (capitalizacion == null) {
                throw new IllegalArgumentException("Una tasa nominal necesita su capitalización");
            }
            if (capitalizacion.dias() > periodo.dias()) {
                throw new IllegalArgumentException("La capitalización no puede ser mayor que el periodo de la tasa");
            }
        }
    }

    public static TasaPactada efectiva(String valor, Periodo periodo) {
        return new TasaPactada(TipoTasa.EFECTIVA, new BigDecimal(valor), periodo, null);
    }

    public static TasaPactada nominal(String valor, Periodo periodo, Periodo capitalizacion) {
        return new TasaPactada(TipoTasa.NOMINAL, new BigDecimal(valor), periodo, capitalizacion);
    }
}
