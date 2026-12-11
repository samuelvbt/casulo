package dev.samuelvbt.casulo.workspace;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

/** Compartilhamento de duas chaves: pedido do dono da família, aceite do dono dos dados, revogação. */
class VisibilityGrantFlowIT extends WorkspaceIntegrationTest {

    @Test
    void sharingNeedsOwnerRequestAndDataOwnerConsentAndCanBeRevoked() throws Exception {
        LoggedUser samuel = registerVerifiedUser("Samuel");
        LoggedUser talita = registerVerifiedUser("Talita");
        String familyId = createFamily(samuel, "Casa");
        joinByLink(samuel, talita, familyId, "MEMBER");

        String request = mvc.perform(as(samuel, json(post("/api/v1/workspaces/" + familyId + "/visibility-grants"), """
                        {"dataOwnerUserId": "%s", "viewerUserId": "%s"}
                        """.formatted(talita.id(), samuel.id()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_CONSENT"))
                .andReturn().getResponse().getContentAsString();
        String grantId = JsonPath.read(request, "$.id");

        // Só a dona dos dados pode aceitar; para o Samuel o pedido "não existe".
        mvc.perform(as(samuel, json(post("/api/v1/visibility-grants/" + grantId + "/consent"), """
                        {"termsVersion": "2026-12"}
                        """)))
                .andExpect(status().isNotFound());

        mvc.perform(as(talita, get("/api/v1/visibility-grants/pending")))
                .andExpect(jsonPath("$[0].id").value(grantId));
        mvc.perform(as(talita, json(post("/api/v1/visibility-grants/" + grantId + "/consent"), """
                        {"termsVersion": "2026-12"}
                        """)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.termsVersion").value("2026-12"));

        mvc.perform(as(talita, post("/api/v1/visibility-grants/" + grantId + "/revoke")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVOKED"));
    }

    @Test
    void consentRequiresTheCurrentTermsVersion() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dona");
        LoggedUser member = registerVerifiedUser("Membro");
        String familyId = createFamily(owner, "Termos");
        joinByLink(owner, member, familyId, "MEMBER");
        String request = mvc.perform(as(owner, json(post("/api/v1/workspaces/" + familyId + "/visibility-grants"), """
                        {"dataOwnerUserId": "%s", "viewerUserId": "%s"}
                        """.formatted(member.id(), owner.id()))))
                .andReturn().getResponse().getContentAsString();
        String grantId = JsonPath.read(request, "$.id");

        mvc.perform(as(member, json(post("/api/v1/visibility-grants/" + grantId + "/consent"), """
                        {"termsVersion": "2020-01"}
                        """)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("OUTDATED_TERMS"));
    }

    @Test
    void onlyTheFamilyOwnerCanRequestSharing() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dono");
        LoggedUser member = registerVerifiedUser("Membro");
        String familyId = createFamily(owner, "Só dono");
        joinByLink(owner, member, familyId, "MEMBER");

        mvc.perform(as(member, json(post("/api/v1/workspaces/" + familyId + "/visibility-grants"), """
                        {"dataOwnerUserId": "%s", "viewerUserId": "%s"}
                        """.formatted(owner.id(), member.id()))))
                .andExpect(status().isForbidden());
    }

    @Test
    void personWhoIsNotInTheFamilyCannotBeIncluded() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dono");
        LoggedUser outsider = registerVerifiedUser("Fora");
        String familyId = createFamily(owner, "Fechada");

        mvc.perform(as(owner, json(post("/api/v1/workspaces/" + familyId + "/visibility-grants"), """
                        {"dataOwnerUserId": "%s", "viewerUserId": "%s"}
                        """.formatted(outsider.id(), owner.id()))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("NOT_A_MEMBER"));
    }
}
