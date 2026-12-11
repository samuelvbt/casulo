package dev.samuelvbt.casulo.workspace;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.samuelvbt.casulo.IntegrationTest;

/** Ajudantes para montar famílias nos testes de integração. */
public abstract class WorkspaceIntegrationTest extends IntegrationTest {

    protected String createFamily(LoggedUser owner, String name) throws Exception {
        String created = mvc.perform(as(owner, json(post("/api/v1/workspaces"), """
                        {"name": "%s"}
                        """.formatted(name))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("FAMILY"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(created, "$.id");
    }

    protected void joinByLink(LoggedUser owner, LoggedUser joiner, String familyId, String role) throws Exception {
        String created = mvc.perform(as(owner, json(post("/api/v1/workspaces/" + familyId + "/invitations"), """
                        {"role": "%s"}
                        """.formatted(role))))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(created, "$.linkToken");
        mvc.perform(as(joiner, json(post("/api/v1/invitations/accept-link"), """
                        {"token": "%s"}
                        """.formatted(token))))
                .andExpect(status().isOk());
    }
}
