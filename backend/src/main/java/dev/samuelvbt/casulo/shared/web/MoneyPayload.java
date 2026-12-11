package dev.samuelvbt.casulo.shared.web;

import dev.samuelvbt.casulo.shared.domain.Money;
import dev.samuelvbt.casulo.shared.error.DomainException;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Dinheiro como aparece no JSON: {@code {"amount": 450.00, "currency": "BRL"}}.
 *
 * <p>A borda da API só aceita BRL por enquanto; o {@link Money} em si continua multimoeda.
 */
public record MoneyPayload(@NotNull BigDecimal amount, @NotNull String currency) {

    /** NUMERIC(19,2): até 17 dígitos antes da vírgula. */
    private static final int MAX_INTEGER_DIGITS = 17;

    public Money toMoney() {
        if (!Money.BRL.getCurrencyCode().equals(currency)) {
            throw DomainException.badRequest("UNSUPPORTED_CURRENCY", "Só aceitamos valores em BRL por enquanto.");
        }
        if (Money.hasMoreThanTwoDecimals(amount) || amount.precision() - amount.scale() > MAX_INTEGER_DIGITS) {
            throw DomainException.badRequest("INVALID_AMOUNT", "Valor inválido: use no máximo duas casas decimais.");
        }
        return Money.of(amount, Money.BRL);
    }

    public static MoneyPayload from(Money money) {
        return new MoneyPayload(money.amount(), money.currency().getCurrencyCode());
    }
}
