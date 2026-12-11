package dev.samuelvbt.casulo.notification;

import dev.samuelvbt.casulo.identity.api.EmailVerificationRequested;
import dev.samuelvbt.casulo.shared.config.AppProperties;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * E-mails de conta.
 *
 * <p>{@code @TransactionalEventListener} só roda depois do COMMIT. Se o cadastro falhar e
 * for desfeito, nenhum e-mail sai com um link que não funciona.
 */
@Component
class AccountEmails {

    private final EmailSender sender;
    private final AppProperties properties;

    AccountEmails(EmailSender sender, AppProperties properties) {
        this.sender = sender;
        this.properties = properties;
    }

    @TransactionalEventListener
    void on(EmailVerificationRequested event) {
        String link = properties.frontendBaseUrl() + "/verificar-email?token=" + event.rawToken();
        String body = """
                Olá, %s!

                Para ativar sua conta no Casulo, abra o link abaixo:
                %s

                O link vale por 24 horas. Se não foi você que criou a conta, ignore este e-mail.
                """.formatted(event.name(), link);
        sender.send(event.email(), "Confirme seu e-mail no Casulo", body);
    }
}
