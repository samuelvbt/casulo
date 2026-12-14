package dev.samuelvbt.casulo.finance.web;

import dev.samuelvbt.casulo.finance.domain.PaymentMethodScope;
import dev.samuelvbt.casulo.finance.domain.PaymentMethodType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class PaymentMethodRequests {

    private PaymentMethodRequests() {
    }

    /** O dono de uma forma individual é sempre quem chama; {@code ownerUserId} no corpo é ignorado. */
    public record CreatePaymentMethodRequest(
            @NotBlank @Size(max = 60) String name,
            @NotNull PaymentMethodType type,
            @NotNull PaymentMethodScope scope) {
    }

    /** Edição só renomeia: tipo, escopo e dono nunca mudam. */
    public record UpdatePaymentMethodRequest(@NotBlank @Size(max = 60) String name) {
    }
}
