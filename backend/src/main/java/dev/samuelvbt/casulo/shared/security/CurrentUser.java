package dev.samuelvbt.casulo.shared.security;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/** Extrai o id do usuário logado do token de acesso (o "sub" do JWT). */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static UUID idOf(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
