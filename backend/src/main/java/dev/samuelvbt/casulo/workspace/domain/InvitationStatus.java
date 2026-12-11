package dev.samuelvbt.casulo.workspace.domain;

/** Convite vencido continua PENDING no banco; a expiração é calculada pela data. */
public enum InvitationStatus {
    PENDING,
    ACCEPTED,
    REJECTED,
    REVOKED
}
