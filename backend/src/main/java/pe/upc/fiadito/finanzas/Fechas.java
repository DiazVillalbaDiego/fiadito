package pe.upc.fiadito.finanzas;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;

/**
 * Manejo de fechas del crédito: conteo de días 30/360 y ciclo (corte y pago) de cada compra.
 */
public final class Fechas {

    private Fechas() {
    }

    /** Ciclo de facturación al que pertenece una compra. */
    public record Ciclo(LocalDate fechaCorte, LocalDate fechaPago) {
    }

    /**
     * Días entre dos fechas con mes comercial de 30 días (método 30/360 europeo).
     * Ejemplo: del 15/09 al 26/11 son 71 días.
     */
    public static int dias360(LocalDate desde, LocalDate hasta) {
        int d1 = Math.min(desde.getDayOfMonth(), 30);
        int d2 = Math.min(hasta.getDayOfMonth(), 30);
        return (hasta.getYear() - desde.getYear()) * 360
                + (hasta.getMonthValue() - desde.getMonthValue()) * 30
                + (d2 - d1);
    }

    /** Fecha con el día indicado dentro de un mes (si el mes es más corto, usa su último día). */
    public static LocalDate diaDelMes(YearMonth mes, int dia) {
        return mes.atDay(Math.min(dia, mes.lengthOfMonth()));
    }

    /**
     * Si la compra es hasta la fecha y hora de corte del mes, se paga en la fecha de pago de ese mes;
     * si es después, pasa al ciclo del mes siguiente.
     */
    public static Ciclo cicloDeCompra(LocalDateTime fechaCompra, int diaCorte, LocalTime horaCorte, int diaPago) {
        if (diaPago <= diaCorte) {
            throw new IllegalArgumentException("El día de pago debe ser posterior al día de corte");
        }
        YearMonth mes = YearMonth.from(fechaCompra);
        LocalDateTime corteDelMes = diaDelMes(mes, diaCorte).atTime(horaCorte);
        if (fechaCompra.isAfter(corteDelMes)) {
            mes = mes.plusMonths(1);
        }
        return new Ciclo(diaDelMes(mes, diaCorte), diaDelMes(mes, diaPago));
    }

    /** Ciclo cuya fecha de corte es la indicada (para generar estados de cuenta). */
    public static Ciclo cicloConCorte(LocalDate fechaCorte, int diaPago) {
        return new Ciclo(fechaCorte, diaDelMes(YearMonth.from(fechaCorte), diaPago));
    }
}
