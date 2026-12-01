package pe.upc.fiadito.clientes;

import pe.upc.fiadito.finanzas.Periodo;
import pe.upc.fiadito.finanzas.TasaPactada;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Arma textos cortos de una tasa para mostrar en pantalla, por ejemplo "TNA 30% cap. diaria".
 */
public final class TextoTasa {

    private TextoTasa() {
    }

    public static String de(TasaPactada t) {
        String sigla = (t.tipo() == TasaPactada.TipoTasa.NOMINAL ? "TN" : "TE") + letra(t.periodo());
        String texto = sigla + " " + porcentaje(t.valor());
        if (t.tipo() == TasaPactada.TipoTasa.NOMINAL) {
            texto += " cap. " + t.capitalizacion().name().toLowerCase();
        }
        return texto;
    }

    public static String porcentaje(BigDecimal proporcion) {
        return proporcion.multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + "%";
    }

    public static String porcentaje(double proporcion) {
        return BigDecimal.valueOf(proporcion * 100).setScale(2, RoundingMode.HALF_UP).toPlainString() + "%";
    }

    private static String letra(Periodo p) {
        return switch (p) {
            case DIARIA -> "D";
            case QUINCENAL -> "Q";
            case MENSUAL -> "M";
            case BIMESTRAL -> "B";
            case TRIMESTRAL -> "T";
            case CUATRIMESTRAL -> "C";
            case SEMESTRAL -> "S";
            case ANUAL -> "A";
        };
    }
}
