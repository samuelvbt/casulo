package dev.samuelvbt.casulo.workspace.application;

import dev.samuelvbt.casulo.identity.api.UserRegistered;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Cria o espaço pessoal quando uma conta nasce.
 *
 * <p>É um {@code @EventListener} comum: roda na mesma thread e na mesma transação do cadastro.
 * Se a criação do espaço falhar, o cadastro inteiro é desfeito. Nunca fica uma conta sem espaço.
 */
@Component
class PersonalWorkspaceCreator {

    private final WorkspaceService workspaces;

    PersonalWorkspaceCreator(WorkspaceService workspaces) {
        this.workspaces = workspaces;
    }

    @EventListener
    void on(UserRegistered event) {
        workspaces.createPersonalWorkspace(event.userId());
    }
}
