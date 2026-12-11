package dev.samuelvbt.casulo.workspace;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

class FamilyFlowIT extends WorkspaceIntegrationTest {

    @Test
    void everyNewAccountGetsAPersonalSpace() throws Exception {
        LoggedUser samuel = registerVerifiedUser("Samuel");

        mvc.perform(as(samuel, get("/api/v1/workspaces")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("PERSONAL"))
                .andExpect(jsonPath("$[0].myRole").value("OWNER"));
    }

    @Test
    void ownerInvitesByPublicCodeAndInviteeAccepts() throws Exception {
        LoggedUser samuel = registerVerifiedUser("Samuel");
        LoggedUser talita = registerVerifiedUser("Talita");
        String familyId = createFamily(samuel, "Casa");

        String invitation = mvc.perform(as(samuel, json(post("/api/v1/workspaces/" + familyId + "/invitations"), """
                        {"role": "MEMBER", "inviteeCode": "%s"}
                        """.formatted(talita.publicCode()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.inviteeName").value("Talita"))
                .andReturn().getResponse().getContentAsString();
        String invitationId = JsonPath.read(invitation, "$.id");

        mvc.perform(as(talita, get("/api/v1/invitations/pending")))
                .andExpect(jsonPath("$[0].workspaceName").value("Casa"))
                .andExpect(jsonPath("$[0].invitedByName").value("Samuel"));
        mvc.perform(as(talita, post("/api/v1/invitations/" + invitationId + "/accept")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.myRole").value("MEMBER"));

        mvc.perform(as(samuel, get("/api/v1/workspaces/" + familyId)))
                .andExpect(jsonPath("$.members.length()").value(2));
    }

    @Test
    void linkInvitationIsSingleUse() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dono");
        LoggedUser first = registerVerifiedUser("Primeiro");
        LoggedUser second = registerVerifiedUser("Segundo");
        String familyId = createFamily(owner, "Família Link");

        String created = mvc.perform(as(owner, json(post("/api/v1/workspaces/" + familyId + "/invitations"), """
                        {"role": "VIEWER"}
                        """)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.linkUrl").exists())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(created, "$.linkToken");
        String body = """
                {"token": "%s"}
                """.formatted(token);

        mvc.perform(as(first, json(post("/api/v1/invitations/accept-link"), body))).andExpect(status().isOk());
        mvc.perform(as(second, json(post("/api/v1/invitations/accept-link"), body)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVITATION_CLOSED"));
    }

    @Test
    void outsidersCannotSeeAFamilyNotEvenItsExistence() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dona");
        LoggedUser stranger = registerVerifiedUser("Estranho");
        String familyId = createFamily(owner, "Privada");

        mvc.perform(as(stranger, get("/api/v1/workspaces/" + familyId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("WORKSPACE_NOT_FOUND"));
    }

    @Test
    void viewerCannotInviteAndOwnerCannotLeave() throws Exception {
        LoggedUser owner = registerVerifiedUser("Mãe");
        LoggedUser viewer = registerVerifiedUser("Filho");
        String familyId = createFamily(owner, "Lar");
        joinByLink(owner, viewer, familyId, "VIEWER");

        mvc.perform(as(viewer, json(post("/api/v1/workspaces/" + familyId + "/invitations"), """
                        {"role": "MEMBER"}
                        """)))
                .andExpect(status().isForbidden());
        mvc.perform(as(owner, delete("/api/v1/workspaces/" + familyId + "/members/" + owner.id())))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("OWNER_CANNOT_LEAVE"));
    }

    @Test
    void ownerPromotesMemberToAdmin() throws Exception {
        LoggedUser owner = registerVerifiedUser("Pai");
        LoggedUser member = registerVerifiedUser("Tia");
        String familyId = createFamily(owner, "Grande");
        joinByLink(owner, member, familyId, "MEMBER");

        mvc.perform(as(owner, json(patch("/api/v1/workspaces/" + familyId + "/members/" + member.id()), """
                        {"role": "ADMIN"}
                        """)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void personalSpaceDoesNotAcceptInvitations() throws Exception {
        LoggedUser user = registerVerifiedUser("Solo");
        String workspaces = mvc.perform(as(user, get("/api/v1/workspaces"))).andReturn().getResponse().getContentAsString();
        String personalId = JsonPath.read(workspaces, "$[0].id");

        mvc.perform(as(user, json(post("/api/v1/workspaces/" + personalId + "/invitations"), """
                        {"role": "MEMBER"}
                        """)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PERSONAL_WORKSPACE"));
    }
}
