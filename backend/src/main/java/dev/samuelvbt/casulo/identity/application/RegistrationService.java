package dev.samuelvbt.casulo.identity.application;

import dev.samuelvbt.casulo.identity.api.EmailVerificationRequested;
import dev.samuelvbt.casulo.identity.api.UserRegistered;
import dev.samuelvbt.casulo.identity.domain.EmailVerificationToken;
import dev.samuelvbt.casulo.identity.domain.EmailVerificationTokenRepository;
import dev.samuelvbt.casulo.identity.domain.PublicCodeGenerator;
import dev.samuelvbt.casulo.identity.domain.User;
import dev.samuelvbt.casulo.identity.domain.UserRepository;
import dev.samuelvbt.casulo.shared.config.AppProperties;
import dev.samuelvbt.casulo.shared.error.DomainException;
import dev.samuelvbt.casulo.shared.security.SecureTokens;
import java.time.Clock;
import java.time.Instant;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cadastro e verificação de e-mail.
 *
 * <p>O cadastro nunca diz se o e-mail já existe: a resposta é sempre a mesma. Assim ninguém
 * descobre quem usa o Casulo testando e-mails (enumeração de contas).
 */
@Service
@Transactional
public class RegistrationService {

    private final UserRepository users;
    private final EmailVerificationTokenRepository verificationTokens;
    private final PublicCodeGenerator publicCodes;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;
    private final AppProperties properties;
    private final Clock clock;

    public RegistrationService(
            UserRepository users,
            EmailVerificationTokenRepository verificationTokens,
            PublicCodeGenerator publicCodes,
            PasswordEncoder passwordEncoder,
            ApplicationEventPublisher events,
            AppProperties properties,
            Clock clock) {
        this.users = users;
        this.verificationTokens = verificationTokens;
        this.publicCodes = publicCodes;
        this.passwordEncoder = passwordEncoder;
        this.events = events;
        this.properties = properties;
        this.clock = clock;
    }

    public void register(String name, String email, String rawPassword) {
        users.findByEmail(User.normalizeEmail(email))
                .ifPresentOrElse(this::resendIfNotVerified, () -> createAccount(name, email, rawPassword));
    }

    public void verifyEmail(String rawToken) {
        Instant now = clock.instant();
        EmailVerificationToken token = verificationTokens.findByTokenHash(SecureTokens.hash(rawToken))
                .filter(candidate -> candidate.isUsable(now))
                .orElseThrow(() -> DomainException.badRequest(
                        "INVALID_VERIFICATION_TOKEN", "Link de verificação inválido ou expirado."));
        User user = users.getReferenceById(token.getUserId());
        user.markEmailVerified(now);
        token.markUsed(now);
    }

    public void resendVerification(String email) {
        users.findByEmail(User.normalizeEmail(email)).ifPresent(this::resendIfNotVerified);
    }

    private void createAccount(String name, String email, String rawPassword) {
        User user = users.save(new User(name, email, passwordEncoder.encode(rawPassword), publicCodes.generateUnique()));
        events.publishEvent(new UserRegistered(user.getId(), user.getName()));
        sendVerification(user);
    }

    private void resendIfNotVerified(User user) {
        if (!user.isEmailVerified()) {
            sendVerification(user);
        }
    }

    private void sendVerification(User user) {
        Instant now = clock.instant();
        verificationTokens.invalidateOpenTokensOf(user.getId(), now);
        String rawToken = SecureTokens.newToken();
        Instant expiresAt = now.plus(properties.verificationTtl());
        verificationTokens.save(new EmailVerificationToken(user.getId(), SecureTokens.hash(rawToken), expiresAt));
        events.publishEvent(new EmailVerificationRequested(user.getId(), user.getName(), user.getEmail(), rawToken));
    }
}
