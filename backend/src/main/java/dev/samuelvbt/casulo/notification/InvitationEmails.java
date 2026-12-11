package dev.samuelvbt.casulo.notification;

import dev.samuelvbt.casulo.identity.api.UserDirectory;
import dev.samuelvbt.casulo.workspace.api.InvitationCreated;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Avisa por e-mail quem foi convidado pelo código público. */
@Component
class InvitationEmails {

    private final EmailSender sender;
    private final UserDirectory userDirectory;

    InvitationEmails(EmailSender sender, UserDirectory userDirectory) {
        this.sender = sender;
        this.userDirectory = userDirectory;
    }

    @TransactionalEventListener
    void on(InvitationCreated event) {
        userDirectory.findContact(event.inviteeUserId()).ifPresent(contact -> {
            String body = """
                    Olá, %s!

                    %s convidou você para a família "%s" no Casulo.
                    Abra o app e veja seus convites para aceitar ou recusar.
                    """.formatted(contact.name(), event.invitedByName(), event.workspaceName());
            sender.send(contact.email(), "Você recebeu um convite no Casulo", body);
        });
    }
}
