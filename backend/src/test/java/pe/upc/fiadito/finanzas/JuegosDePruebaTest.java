package pe.upc.fiadito.finanzas;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Comprueba las fórmulas contra los juegos de prueba 1 y 2 del informe (Fiadito_Juegos_de_Prueba.xlsx).
 */
class JuegosDePruebaTest {

    private static final LocalTime CORTE = LocalTime.of(23, 59);

    private static BigDecimal s(String v) {
        return new BigDecimal(v);
    }

    private static String pct(double tasa) {
        return BigDecimal.valueOf(tasa * 100).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    @Test
    @DisplayName("Juego 1: compra en cuotas con 11 días de gracia")
    void juego1() {
        double ted = Tasas.diaria(TasaPactada.efectiva("0.45", Periodo.ANUAL));
        assertEquals("0.001032654", Redondeo.tasa(ted).setScale(9, RoundingMode.HALF_UP).toPlainString());

        Fechas.Ciclo ciclo = Fechas.cicloDeCompra(LocalDateTime.of(2026, 9, 15, 10, 24), 20, CORTE, 26);
        assertEquals(LocalDate.of(2026, 9, 26), ciclo.fechaPago());

        MetodoFrances.Resultado r = MetodoFrances.calcular(s("600.00"), ted, 3, LocalDate.of(2026, 9, 15), ciclo.fechaPago());
        assertEquals(11, r.diasGracia());
        assertEquals(s("606.85"), r.capitalCapitalizado());
        assertEquals(s("215.14"), r.cuota());
        assertEquals("0.031447989", Redondeo.tasa(r.tem()).toPlainString());

        List<MetodoFrances.Fila> c = r.cronograma();
        assertEquals(s("19.08"), c.get(0).interes());
        assertEquals(s("196.06"), c.get(0).amortizacion());
        assertEquals(s("410.79"), c.get(0).saldoFinal());
        assertEquals(s("12.92"), c.get(1).interes());
        assertEquals(s("208.57"), c.get(1).saldoFinal());
        assertEquals(s("6.56"), c.get(2).interes());
        assertEquals(s("215.13"), c.get(2).cuota());
        assertEquals(s("0.00"), c.get(2).saldoFinal());
        assertEquals(LocalDate.of(2026, 12, 26), c.get(2).fecha());
        assertEquals(101, c.get(2).diasDesdeCompra());

        assertEquals("45.00", pct(r.tcea()));
    }

    @Test
    @DisplayName("Juego 2: compras a fin de mes con TNA y 6 días de mora")
    void juego2() {
        TasaPactada tna = TasaPactada.nominal("0.30", Periodo.ANUAL, Periodo.DIARIA);
        double ted = Tasas.diaria(tna);
        double tedMor = Tasas.diaria(TasaPactada.efectiva("0.15", Periodo.ANUAL));
        assertEquals("34.97", pct(Tasas.anual(tna)));

        LocalDate pago = LocalDate.of(2026, 9, 26);
        BigDecimal i1 = InteresFinDeMes.interes(s("45.50"), ted, LocalDate.of(2026, 9, 3), pago);
        BigDecimal i2 = InteresFinDeMes.interes(s("120.00"), ted, LocalDate.of(2026, 9, 10), pago);
        BigDecimal i3 = InteresFinDeMes.interes(s("38.90"), ted, LocalDate.of(2026, 9, 18), pago);
        assertEquals(s("0.88"), i1);
        assertEquals(s("1.61"), i2);
        assertEquals(s("0.26"), i3);

        Fechas.Ciclo despuesDelCorte = Fechas.cicloDeCompra(LocalDateTime.of(2026, 9, 22, 18, 40), 20, CORTE, 26);
        assertEquals(LocalDate.of(2026, 10, 26), despuesDelCorte.fechaPago());

        BigDecimal deuda = s("204.40").add(i1).add(i2).add(i3);
        assertEquals(s("207.15"), deuda);

        Mora.Resultado mora = Mora.calcular(deuda, ted, tedMor, pago, LocalDate.of(2026, 10, 2));
        assertEquals(6, mora.diasMora());
        assertEquals(s("1.04"), mora.interesCompensatorio());
        assertEquals(s("0.48"), mora.interesMoratorio());
        assertEquals(s("208.67"), mora.total());

        Mora.Imputacion imp = Mora.imputar(mora.total(), mora.interesMoratorio(), s("2.75").add(mora.interesCompensatorio()), s("204.40"));
        assertEquals(s("0.48"), imp.mora());
        assertEquals(s("3.79"), imp.interes());
        assertEquals(s("204.40"), imp.capital());

        List<Tcea.Flujo> sinMora = List.of(new Tcea.Flujo(0, s("-45.50")), new Tcea.Flujo(7, s("-120.00")),
                new Tcea.Flujo(15, s("-38.90")), new Tcea.Flujo(23, s("207.15")));
        assertEquals("34.97", pct(Tcea.calcular(sinMora)));
        List<Tcea.Flujo> conMora = List.of(new Tcea.Flujo(0, s("-45.50")), new Tcea.Flujo(7, s("-120.00")),
                new Tcea.Flujo(15, s("-38.90")), new Tcea.Flujo(29, s("208.67")));
        assertEquals("40.16", pct(Tcea.calcular(conMora)));
    }

    @Test
    @DisplayName("Días 30/360 y meses cortos")
    void fechas() {
        assertEquals(71, Fechas.dias360(LocalDate.of(2026, 9, 15), LocalDate.of(2026, 11, 26)));
        assertEquals(28, Fechas.dias360(LocalDate.of(2026, 10, 28), LocalDate.of(2026, 11, 26)));
        assertEquals(LocalDate.of(2027, 2, 28), Fechas.diaDelMes(java.time.YearMonth.of(2027, 2), 30));
    }

    @Test
    @DisplayName("Tope BCRP nov 2026 – abr 2027")
    void tope() {
        BigDecimal tope = s("1.1468");
        assertEquals(true, Tasas.dentroDelTope(TasaPactada.efectiva("0.45", Periodo.ANUAL), tope));
        assertEquals(false, Tasas.dentroDelTope(TasaPactada.efectiva("1.30", Periodo.ANUAL), tope));
        assertEquals(true, Tasas.moratoriaDentroDelTope(TasaPactada.efectiva("0.15", Periodo.ANUAL), tope, s("0.15")));
    }
}
