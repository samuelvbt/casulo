package dev.samuelvbt.casulo.workspace.domain;

/** Ações protegidas dentro de um espaço e quais papéis podem executá-las. */
public enum WorkspacePermission {
    CREATE_ENTRIES,
    INVITE_MEMBERS,
    MANAGE_MEMBERS,
    /** Cadastros financeiros da família: categorias, formas de pagamento, cartões, contas fixas, rendas. */
    MANAGE_FAMILY_RECORDS,
    REQUEST_VISIBILITY;

    public boolean isGrantedTo(WorkspaceRole role) {
        return switch (this) {
            case CREATE_ENTRIES -> role != WorkspaceRole.VIEWER;
            case INVITE_MEMBERS, MANAGE_MEMBERS, MANAGE_FAMILY_RECORDS ->
                    role == WorkspaceRole.OWNER || role == WorkspaceRole.ADMIN;
            case REQUEST_VISIBILITY -> role == WorkspaceRole.OWNER;
        };
    }
}
