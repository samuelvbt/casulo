package dev.samuelvbt.casulo.identity.application;

import dev.samuelvbt.casulo.identity.domain.User;
import dev.samuelvbt.casulo.shared.config.AppProperties;
import dev.samuelvbt.casulo.shared.security.JwtConfig;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/** Emite o JWT de acesso. O "sub" é o id do usuário; nada sensível vai no token. */
@Component
public class AccessTokenIssuer {

    private final JwtEncoder jwtEncoder;
    private final Duration accessTokenTtl;
    private final Clock clock;

    public AccessTokenIssuer(JwtEncoder jwtEncoder, AppProperties properties, Clock clock) {
        this.jwtEncoder = jwtEncoder;
        this.accessTokenTtl = properties.jwt().accessTokenTtl();
        this.clock = clock;
    }

    public String issueFor(User user) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.ISSUER)
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(accessTokenTtl))
                .claim("name", user.getName())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public long ttlInSeconds() {
        return accessTokenTtl.toSeconds();
    }
}
