package dev.samuelvbt.casulo.identity.web;

import dev.samuelvbt.casulo.identity.application.AuthenticationService;
import dev.samuelvbt.casulo.identity.application.RegistrationService;
import dev.samuelvbt.casulo.identity.web.AuthRequests.LoginRequest;
import dev.samuelvbt.casulo.identity.web.AuthRequests.RefreshTokenRequest;
import dev.samuelvbt.casulo.identity.web.AuthRequests.RegisterRequest;
import dev.samuelvbt.casulo.identity.web.AuthRequests.ResendVerificationRequest;
import dev.samuelvbt.casulo.identity.web.AuthRequests.VerifyEmailRequest;
import dev.samuelvbt.casulo.identity.web.AuthResponses.MessageResponse;
import dev.samuelvbt.casulo.identity.web.AuthResponses.TokenResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Rotas públicas de conta. O controller só traduz HTTP; as regras ficam nos serviços. */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String CHECK_YOUR_EMAIL =
            "Se o e-mail puder ser usado, enviamos um link de confirmação. Confira sua caixa de entrada.";

    private final RegistrationService registration;
    private final AuthenticationService authentication;

    public AuthController(RegistrationService registration, AuthenticationService authentication) {
        this.registration = registration;
        this.authentication = authentication;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public MessageResponse register(@Valid @RequestBody RegisterRequest request) {
        registration.register(request.name(), request.email(), request.password());
        return new MessageResponse(CHECK_YOUR_EMAIL);
    }

    @PostMapping("/verify-email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        registration.verifyEmail(request.token());
    }

    @PostMapping("/resend-verification")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public MessageResponse resendVerification(@Valid @RequestBody ResendVerificationRequest request) {
        registration.resendVerification(request.email());
        return new MessageResponse(CHECK_YOUR_EMAIL);
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return TokenResponse.from(authentication.login(request.email(), request.password()));
    }

    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return TokenResponse.from(authentication.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshTokenRequest request) {
        authentication.logout(request.refreshToken());
    }
}
