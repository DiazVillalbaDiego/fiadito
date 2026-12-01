package pe.upc.fiadito.finanzas;

/**
 * Periodos de tasa y de capitalización con su número de días (año comercial de 360 días).
 */
public enum Periodo {
    DIARIA(1),
    QUINCENAL(15),
    MENSUAL(30),
    BIMESTRAL(60),
    TRIMESTRAL(90),
    CUATRIMESTRAL(120),
    SEMESTRAL(180),
    ANUAL(360);

    private final int dias;

    Periodo(int dias) {
        this.dias = dias;
    }

    public int dias() {
        return dias;
    }
}
