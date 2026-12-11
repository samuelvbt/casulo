package dev.samuelvbt.casulo.identity.web;

import dev.samuelvbt.casulo.identity.application.TokenPair;
import java.util.UUID;

public final class AuthResponses {

    private AuthResponses() {
    }

    public record MessageResponse(String message) {
    }

    public record TokenResponse(String accessToken, String tokenType, long expiresIn, String refreshToken) {

        static TokenResponse from(TokenPair pair) {
            return new TokenResponse(pair.accessToken(), "Bearer", pair.accessTokenExpiresInSeconds(), pair.refreshToken());
        }
    }

    public record ProfileResponse(UUID id, String name, String email, String publicCode) {
    }

    public record PublicUserResponse(String name, String publicCode) {
    }
}
