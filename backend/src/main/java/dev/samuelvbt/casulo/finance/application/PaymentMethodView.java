package dev.samuelvbt.casulo.finance.application;

import dev.samuelvbt.casulo.finance.domain.PaymentMethod;
import dev.samuelvbt.casulo.finance.domain.PaymentMethodScope;
import dev.samuelvbt.casulo.finance.domain.PaymentMethodType;
import java.util.UUID;

public record PaymentMethodView(UUID id, String name, PaymentMethodType type, PaymentMethodScope scope,
                                UUID ownerUserId) {

    static PaymentMethodView of(PaymentMethod method) {
        return new PaymentMethodView(method.getId(), method.getName(), method.getType(), method.getScope(),
                method.getOwnerUserId());
    }
}
