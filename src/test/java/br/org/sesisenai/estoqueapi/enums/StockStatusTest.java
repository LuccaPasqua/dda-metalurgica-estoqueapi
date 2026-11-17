package br.org.sesisenai.estoqueapi.enums;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static br.org.sesisenai.estoqueapi.enums.StockStatus.ATTENTION;
import static br.org.sesisenai.estoqueapi.enums.StockStatus.CRITICAL;
import static br.org.sesisenai.estoqueapi.enums.StockStatus.OK;
import static org.assertj.core.api.Assertions.assertThat;

class StockStatusTest {

    @Test
    void semMinimoConfiguradoOItemNaoEhMonitorado() {
        assertThat(StockStatus.of(bd("0"), bd("0"))).isEqualTo(OK);
        assertThat(StockStatus.of(bd("5"), null)).isEqualTo(OK);
    }

    @Test
    void noMinimoOuAbaixoEhCritico() {
        assertThat(StockStatus.of(bd("20"), bd("20"))).isEqualTo(CRITICAL);
        assertThat(StockStatus.of(bd("0"), bd("20"))).isEqualTo(CRITICAL);
        assertThat(StockStatus.of(bd("19.5"), bd("20"))).isEqualTo(CRITICAL);
    }

    @Test
    void ateVintePorCentoAcimaDoMinimoEhAtencao() {
        assertThat(StockStatus.of(bd("21"), bd("20"))).isEqualTo(ATTENTION);
        assertThat(StockStatus.of(bd("24"), bd("20"))).isEqualTo(ATTENTION);
    }

    @Test
    void acimaDaMargemEhOk() {
        assertThat(StockStatus.of(bd("24.01"), bd("20"))).isEqualTo(OK);
        assertThat(StockStatus.of(bd("100"), bd("20"))).isEqualTo(OK);
    }

    @Test
    void saldoNuloContaComoZero() {
        assertThat(StockStatus.of(null, bd("5"))).isEqualTo(CRITICAL);
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }
}
