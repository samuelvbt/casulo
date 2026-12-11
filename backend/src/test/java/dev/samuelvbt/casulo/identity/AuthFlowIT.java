package dev.samuelvbt.casulo.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.samuelvbt.casulo.IntegrationTest;
import dev.samuelvbt.casulo.identity.api.EmailVerificationRequested;
import org.junit.jupiter.api.Test;

/** Fluxo completo de conta contra o PostgreSQL real. */
class AuthFlowIT extends IntegrationTest {

    @Test
    void newAccountMustVerifyEmailBeforeLogin() throws Exception {
        String email = "ana+" + System.nanoTime() + "@teste.dev";

        register("Ana", email).andExpect(status().isAccepted());
        login(email).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("EMAIL_NOT_VERIFIED"));

        verifyEmail(lastVerificationTokenFor(email)).andExpect(status().isNoContent());
        login(email).andExpect(status().isOk()).andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    void registeringAnExistingEmailLooksTheSameAndCreatesNoSecondAccount() throws Exception {
        LoggedUser existing = registerVerifiedUser("Bia");

        register("Outra Pessoa", existing.email())
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.message").exists());

        long verificationEmailsAfterSecondAttempt = events.stream(EmailVerificationRequested.class)
                .filter(event -> event.email().equals(existing.email()))
                .count();
        assertThat(verificationEmailsAfterSecondAttempt).isEqualTo(1);
    }

    @Test
    void verificationLinkWorksOnlyOnce() throws Exception {
        String email = "caio+" + System.nanoTime() + "@teste.dev";
        register("Caio", email);
        String token = lastVerificationTokenFor(email);

        verifyEmail(token).andExpect(status().isNoContent());
        verifyEmail(token).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_VERIFICATION_TOKEN"));
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSameAnswer() throws Exception {
        LoggedUser user = registerVerifiedUser("Davi");

        mvc.perform(json(post("/api/v1/auth/login"), """
                {"email": "%s", "password": "errada-123"}
                """.formatted(user.email())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        login("ninguem+" + System.nanoTime() + "@teste.dev")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void refreshRotatesTokensAndDetectsReuse() throws Exception {
        LoggedUser user = registerVerifiedUser("Eva");

        String rotated = refresh(user.refreshToken()).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String newRefreshToken = JsonPath.read(rotated, "$.refreshToken");
        assertThat(newRefreshToken).isNotEqualTo(user.refreshToken());

        // Reusar o token antigo indica roubo: recusa e derruba a família inteira, inclusive o novo.
        refresh(user.refreshToken()).andExpect(status().isUnauthorized());
        refresh(newRefreshToken).andExpect(status().isUnauthorized());
    }

    @Test
    void protectedRoutesNeedAToken() throws Exception {
        mvc.perform(get("/api/v1/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void validationErrorsListTheFields() throws Exception {
        mvc.perform(json(post("/api/v1/auth/register"), """
                {"name": "", "email": "nao-e-email", "password": "123"}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[*].field", hasItems("name", "email", "password")));
    }

    private org.springframework.test.web.servlet.ResultActions refresh(String refreshToken) throws Exception {
        return mvc.perform(json(post("/api/v1/auth/refresh"), """
                {"refreshToken": "%s"}
                """.formatted(refreshToken)));
    }
}
