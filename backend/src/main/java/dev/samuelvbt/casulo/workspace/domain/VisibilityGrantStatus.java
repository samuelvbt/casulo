package dev.samuelvbt.casulo.workspace.domain;

public enum VisibilityGrantStatus {
    /** O dono da família pediu; falta o aceite do dono dos dados. */
    PENDING_CONSENT,
    /** O dono dos dados aceitou o termo: o compartilhamento vale. */
    ACTIVE,
    DECLINED,
    REVOKED
}
