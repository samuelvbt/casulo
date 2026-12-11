package dev.samuelvbt.casulo.shared.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configurações do Casulo, lidas do bloco {@code app:} do application.yml. */
@ConfigurationProperties("app")
public record AppProperties(
        String frontendBaseUrl,
        String mailFrom,
        List<String> corsAllowedOrigins,
        Duration verificationTtl,
        Duration invitationTtl,
        String privacyTermsVersion,
        Jwt jwt) {

    public record Jwt(String secret, Duration accessTokenTtl, Duration refreshTokenTtl) {
    }
}
