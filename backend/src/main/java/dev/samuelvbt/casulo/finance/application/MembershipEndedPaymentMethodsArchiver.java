package dev.samuelvbt.casulo.finance.application;

import dev.samuelvbt.casulo.workspace.api.MembershipEnded;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Arquiva as formas de pagamento individuais de quem sai ou é removido do espaço.
 *
 * <p>{@code @EventListener} comum, de propósito: roda na mesma transação da saída.
 * Se falhar, a saída é desfeita.
 */
@Component
class MembershipEndedPaymentMethodsArchiver {

    private final PaymentMethodService paymentMethods;

    MembershipEndedPaymentMethodsArchiver(PaymentMethodService paymentMethods) {
        this.paymentMethods = paymentMethods;
    }

    @EventListener
    void on(MembershipEnded event) {
        paymentMethods.archiveIndividualOf(event.workspaceId(), event.userId());
    }
}
