package dev.samuelvbt.casulo.identity.application;

/** O que o app recebe ao entrar: token de acesso (curto) e refresh token (longo). */
public record TokenPair(String accessToken, long accessTokenExpiresInSeconds, String refreshToken) {
}
