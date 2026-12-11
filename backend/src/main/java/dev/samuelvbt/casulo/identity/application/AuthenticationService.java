package dev.samuelvbt.casulo.identity.application;

import dev.samuelvbt.casulo.identity.domain.RefreshToken;
import dev.samuelvbt.casulo.identity.domain.RefreshTokenRepository;
import dev.samuelvbt.casulo.identity.domain.User;
import dev.samuelvbt.casulo.identity.domain.UserRepository;
import dev.samuelvbt.casulo.shared.config.AppProperties;
import dev.samuelvbt.casulo.shared.error.DomainException;
import dev.samuelvbt.casulo.shared.id.UuidV7;
import dev.samuelvbt.casulo.shared.security.SecureTokens;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Login, renovação e saída. */
@Service
@Transactional
public class AuthenticationService {

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final AccessTokenIssuer accessTokens;
    private final Duration refreshTokenTtl;
    private final Clock clock;

    public AuthenticationService(
            UserRepository users,
            RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder,
            AccessTokenIssuer accessTokens,
            AppProperties properties,
            Clock clock) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.accessTokens = accessTokens;
        this.refreshTokenTtl = properties.jwt().refreshTokenTtl();
        this.clock = clock;
    }

    public TokenPair login(String email, String rawPassword) {
        User user = users.findByEmail(User.normalizeEmail(email))
                .filter(candidate -> passwordEncoder.matches(rawPassword, candidate.getPasswordHash()))
                .orElseThrow(AuthenticationService::invalidCredentials);
        if (!user.isEmailVerified()) {
            throw DomainException.forbidden("EMAIL_NOT_VERIFIED", "Confirme seu e-mail antes de entrar.");
        }
        return issueTokens(user, UuidV7.generate());
    }

    /**
     * Troca um refresh token por um par novo. Se o token já tinha sido usado, a família
     * inteira é revogada. O {@code noRollbackFor} garante que essa revogação fica salva
     * mesmo com a exceção que recusa o pedido.
     */
    @Transactional(noRollbackFor = DomainException.class)
    public TokenPair refresh(String rawRefreshToken) {
        Instant now = clock.instant();
        RefreshToken current = refreshTokens.findByTokenHash(SecureTokens.hash(rawRefreshToken))
                .orElseThrow(AuthenticationService::invalidRefreshToken);
        if (current.isRevoked()) {
            refreshTokens.revokeFamily(current.getFamilyId(), now);
            throw invalidRefreshToken();
        }
        if (current.isExpired(now)) {
            throw invalidRefreshToken();
        }
        User user = users.getReferenceById(current.getUserId());
        IssuedTokens issued = issueTokensWithId(user, current.getFamilyId());
        current.rotateTo(issued.refreshTokenId(), now);
        return issued.pair();
    }

    public void logout(String rawRefreshToken) {
        refreshTokens.findByTokenHash(SecureTokens.hash(rawRefreshToken))
                .ifPresent(token -> refreshTokens.revokeFamily(token.getFamilyId(), clock.instant()));
    }

    private TokenPair issueTokens(User user, UUID familyId) {
        return issueTokensWithId(user, familyId).pair();
    }

    private IssuedTokens issueTokensWithId(User user, UUID familyId) {
        String rawRefreshToken = SecureTokens.newToken();
        Instant expiresAt = clock.instant().plus(refreshTokenTtl);
        RefreshToken saved = refreshTokens.save(
                new RefreshToken(user.getId(), SecureTokens.hash(rawRefreshToken), familyId, expiresAt));
        TokenPair pair = new TokenPair(accessTokens.issueFor(user), accessTokens.ttlInSeconds(), rawRefreshToken);
        return new IssuedTokens(pair, saved.getId());
    }

    private static DomainException invalidCredentials() {
        return DomainException.unauthorized("INVALID_CREDENTIALS", "E-mail ou senha inválidos.");
    }

    private static DomainException invalidRefreshToken() {
        return DomainException.unauthorized("INVALID_REFRESH_TOKEN", "Sessão expirada. Entre novamente.");
    }

    private record IssuedTokens(TokenPair pair, UUID refreshTokenId) {
    }
}
