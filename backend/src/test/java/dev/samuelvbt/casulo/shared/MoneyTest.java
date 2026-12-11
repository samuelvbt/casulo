package dev.samuelvbt.casulo.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.samuelvbt.casulo.shared.domain.Money;
import java.math.BigDecimal;
import java.util.Currency;
import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void somaCentavosSemErro() {
        assertThat(Money.brl("0.10").plus(Money.brl("0.20"))).isEqualTo(Money.brl("0.30"));
        assertThat(Money.brl("0.10").plus(Money.brl("0.20")).amount()).isEqualByComparingTo("0.30");
    }

    @Test
    void normalizaParaDuasCasas() {
        assertThat(Money.brl("5").amount().toPlainString()).isEqualTo("5.00");
        assertThat(Money.brl("5.100").amount().toPlainString()).isEqualTo("5.10");
        assertThat(Money.zero(Money.BRL).amount().toPlainString()).isEqualTo("0.00");
    }

    @Test
    void recusaMaisDeDuasCasas() {
        assertThatThrownBy(() -> Money.brl("10.001")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void recusaSomarMoedasDiferentes() {
        Money usd = Money.of(BigDecimal.ONE, Currency.getInstance("USD"));
        assertThatThrownBy(() -> Money.brl("1.00").plus(usd)).isInstanceOf(IllegalArgumentException.class);
    }
}
