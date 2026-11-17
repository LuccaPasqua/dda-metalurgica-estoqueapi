package br.org.sesisenai.estoqueapi.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CnpjUtilsTest {

    @Test
    void aceitaCnpjNumericoComESemMascara() {
        assertThat(CnpjUtils.isValid("11.222.333/0001-81")).isTrue();
        assertThat(CnpjUtils.isValid("11222333000181")).isTrue();
    }

    @Test
    void aceitaCnpjAlfanumerico() {
        // Exemplo oficial do novo formato (letras nas 12 primeiras posições).
        assertThat(CnpjUtils.isValid("12.ABC.345/01DE-35")).isTrue();
        assertThat(CnpjUtils.isValid("12abc34501de35")).isTrue();
    }

    @Test
    void recusaDigitoVerificadorErrado() {
        assertThat(CnpjUtils.isValid("11222333000182")).isFalse();
        assertThat(CnpjUtils.isValid("12ABC34501DE36")).isFalse();
    }

    @Test
    void recusaFormatosInvalidos() {
        assertThat(CnpjUtils.isValid("00000000000000")).isFalse();
        assertThat(CnpjUtils.isValid("123")).isFalse();
        assertThat(CnpjUtils.isValid("1122233300018A")).isFalse();
        assertThat(CnpjUtils.isValid(null)).isFalse();
    }

    @Test
    void normalizaRemovendoMascaraEDeixandoMaiusculo() {
        assertThat(CnpjUtils.normalize(" 12.abc.345/01de-35 ")).isEqualTo("12ABC34501DE35");
        assertThat(CnpjUtils.normalize("   ")).isNull();
        assertThat(CnpjUtils.normalize(null)).isNull();
    }
}
