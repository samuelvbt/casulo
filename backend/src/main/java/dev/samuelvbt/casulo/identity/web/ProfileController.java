package dev.samuelvbt.casulo.identity.web;

import dev.samuelvbt.casulo.identity.api.UserContact;
import dev.samuelvbt.casulo.identity.api.UserDirectory;
import dev.samuelvbt.casulo.identity.api.UserSummary;
import dev.samuelvbt.casulo.identity.web.AuthResponses.ProfileResponse;
import dev.samuelvbt.casulo.identity.web.AuthResponses.PublicUserResponse;
import dev.samuelvbt.casulo.shared.error.DomainException;
import dev.samuelvbt.casulo.shared.security.CurrentUser;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ProfileController {

    private final UserDirectory directory;

    public ProfileController(UserDirectory directory) {
        this.directory = directory;
    }

    @GetMapping("/me")
    public ProfileResponse me(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = CurrentUser.idOf(jwt);
        UserSummary summary = directory.findById(userId).orElseThrow(ProfileController::userNotFound);
        UserContact contact = directory.findContact(userId).orElseThrow(ProfileController::userNotFound);
        return new ProfileResponse(userId, summary.name(), contact.email(), summary.publicCode());
    }

    /** Busca por código público. Devolve só nome e código: nada que exponha dados pessoais. */
    @GetMapping("/users/by-code/{code}")
    public PublicUserResponse findByCode(@PathVariable String code) {
        return directory.findByPublicCode(code)
                .map(user -> new PublicUserResponse(user.name(), user.publicCode()))
                .orElseThrow(ProfileController::userNotFound);
    }

    private static DomainException userNotFound() {
        return DomainException.notFound("USER_NOT_FOUND", "Pessoa não encontrada.");
    }
}
