package dev.samuelvbt.casulo.workspace.domain;

/**
 * Papel de uma pessoa dentro de um espaço.
 *
 * <ul>
 *   <li>OWNER: dono; faz tudo, inclusive pedir compartilhamento de dados individuais.</li>
 *   <li>ADMIN: gerencia membros e convites (exceto outros admins e o dono).</li>
 *   <li>MEMBER: lança despesas.</li>
 *   <li>VIEWER: só consulta.</li>
 * </ul>
 */
public enum WorkspaceRole {
    OWNER,
    ADMIN,
    MEMBER,
    VIEWER;

    /** Quem pode mexer (mudar papel, remover) em alguém com o papel {@code other}. */
    public boolean canManage(WorkspaceRole other) {
        return switch (this) {
            case OWNER -> other != OWNER;
            case ADMIN -> other == MEMBER || other == VIEWER;
            case MEMBER, VIEWER -> false;
        };
    }

    /** Quem pode dar o papel {@code target} a alguém (num convite ou numa mudança de papel). */
    public boolean canAssign(WorkspaceRole target) {
        return target != OWNER && canManage(target);
    }
}
