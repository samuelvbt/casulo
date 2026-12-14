package dev.samuelvbt.casulo.finance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.samuelvbt.casulo.finance.domain.PaymentMethod;
import dev.samuelvbt.casulo.finance.domain.PaymentMethodRepository;
import dev.samuelvbt.casulo.workspace.WorkspaceIntegrationTest;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;

class PaymentMethodFlowIT extends WorkspaceIntegrationTest {

    @MockitoSpyBean
    private PaymentMethodRepository paymentMethodRepository;

    @Test
    void adminCriaCompartilhadaEViewerLista() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dona");
        LoggedUser admin = registerVerifiedUser("Admin");
        LoggedUser viewer = registerVerifiedUser("Leitor");
        String familyId = createFamily(owner, "Família Souza");
        joinByLink(owner, admin, familyId, "ADMIN");
        joinByLink(owner, viewer, familyId, "VIEWER");

        create(admin, familyId, "Pix conta conjunta", "PIX", "SHARED")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/payment-methods/")))
                .andExpect(jsonPath("$.ownerUserId").value(nullValue()));

        mvc.perform(as(viewer, get(methodsOf(familyId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").exists())
                .andExpect(jsonPath("$[0].name").value("Pix conta conjunta"))
                .andExpect(jsonPath("$[0].type").value("PIX"))
                .andExpect(jsonPath("$[0].scope").value("SHARED"))
                .andExpect(jsonPath("$[0].ownerUserId").value(nullValue()));
    }

    @Test
    void memberCriaIndividualSempreComoDono() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dona");
        LoggedUser member = registerVerifiedUser("Membro");
        LoggedUser viewer = registerVerifiedUser("Leitor");
        String familyId = createFamily(owner, "Família Lima");
        joinByLink(owner, member, familyId, "MEMBER");
        joinByLink(owner, viewer, familyId, "VIEWER");

        mvc.perform(as(member, json(post(methodsOf(familyId)), """
                        {"name": "Débito Nubank", "type": "DEBIT", "scope": "INDIVIDUAL", "ownerUserId": "%s"}
                        """.formatted(owner.id()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerUserId").value(member.id().toString()));

        mvc.perform(as(viewer, get(methodsOf(familyId))))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].scope").value("INDIVIDUAL"))
                .andExpect(jsonPath("$[0].ownerUserId").value(member.id().toString()));
    }

    @Test
    void ownerRenomeiaCompartilhadaEMemberArquivaAPropria() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dona");
        LoggedUser member = registerVerifiedUser("Membro");
        String familyId = createFamily(owner, "Família Reis");
        joinByLink(owner, member, familyId, "MEMBER");
        String pix = idOf(create(owner, familyId, "Pix", "PIX", "SHARED"));
        String debito = idOf(create(member, familyId, "Débito", "DEBIT", "INDIVIDUAL"));

        rename(owner, familyId, pix, "Pix da casa")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Pix da casa"));
        archive(member, familyId, debito).andExpect(status().isNoContent());

        mvc.perform(as(owner, get(methodsOf(familyId))))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Pix da casa"));
        archive(member, familyId, debito)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PAYMENT_METHOD_NOT_FOUND"));
    }

    @Test
    void memberEViewerNaoEscrevemCompartilhada() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dona");
        LoggedUser member = registerVerifiedUser("Membro");
        LoggedUser viewer = registerVerifiedUser("Leitor");
        String familyId = createFamily(owner, "Família Costa");
        joinByLink(owner, member, familyId, "MEMBER");
        joinByLink(owner, viewer, familyId, "VIEWER");
        String pix = idOf(create(owner, familyId, "Pix", "PIX", "SHARED"));

        for (LoggedUser user : List.of(member, viewer)) {
            create(user, familyId, "Dinheiro", "CASH", "SHARED")
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("PERMISSION_DENIED"));
            rename(user, familyId, pix, "Outro")
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("PERMISSION_DENIED"));
            archive(user, familyId, pix)
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("PERMISSION_DENIED"));
        }
        mvc.perform(as(owner, get(methodsOf(familyId))))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Pix"));
    }

    @Test
    void ownerNaoMexeNaIndividualDoMemberEViewerNaoCriaIndividual() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dona");
        LoggedUser member = registerVerifiedUser("Membro");
        LoggedUser viewer = registerVerifiedUser("Leitor");
        String familyId = createFamily(owner, "Família Dias");
        joinByLink(owner, member, familyId, "MEMBER");
        joinByLink(owner, viewer, familyId, "VIEWER");
        String debito = idOf(create(member, familyId, "Débito", "DEBIT", "INDIVIDUAL"));

        archive(owner, familyId, debito)
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("NOT_PAYMENT_METHOD_OWNER"));
        rename(owner, familyId, debito, "Meu")
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("NOT_PAYMENT_METHOD_OWNER"));
        create(viewer, familyId, "Dinheiro", "CASH", "INDIVIDUAL")
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("PERMISSION_DENIED"));

        mvc.perform(as(owner, get(methodsOf(familyId))))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Débito"));
    }

    @Test
    void naoMembroRecebe404EmTodasAsRotas() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dona");
        LoggedUser stranger = registerVerifiedUser("Estranho");
        String familyId = createFamily(owner, "Família Neves");
        String pix = idOf(create(owner, familyId, "Pix", "PIX", "SHARED"));

        List<ResultActions> attempts = List.of(
                mvc.perform(as(stranger, get(methodsOf(familyId)))),
                create(stranger, familyId, "X", "CASH", "INDIVIDUAL"),
                rename(stranger, familyId, pix, "Y"),
                archive(stranger, familyId, pix));
        for (ResultActions attempt : attempts) {
            attempt.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("WORKSPACE_NOT_FOUND"));
        }
    }

    @Test
    void validacoesETipoImutavel() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dona");
        LoggedUser member = registerVerifiedUser("Membro");
        LoggedUser other = registerVerifiedUser("Outro");
        String familyId = createFamily(owner, "Família Prado");
        joinByLink(owner, member, familyId, "MEMBER");
        joinByLink(owner, other, familyId, "MEMBER");

        create(owner, familyId, "Cartão", "CREDIT_CARD", "SHARED").andExpect(status().isBadRequest());
        create(owner, familyId, " ", "PIX", "SHARED").andExpect(status().isBadRequest());

        String pix = idOf(create(owner, familyId, "Pix", "PIX", "SHARED"));
        mvc.perform(as(owner, json(put(methodsOf(familyId) + "/" + pix), """
                        {"name": "Pix", "type": "CASH"}
                        """)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("PIX"));

        create(member, familyId, "Débito Nubank", "DEBIT", "INDIVIDUAL").andExpect(status().isCreated());
        create(member, familyId, "débito nubank", "DEBIT", "INDIVIDUAL")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PAYMENT_METHOD_NAME_TAKEN"));
        create(other, familyId, "Débito Nubank", "DEBIT", "INDIVIDUAL").andExpect(status().isCreated());
        create(owner, familyId, "PIX", "PIX", "SHARED")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PAYMENT_METHOD_NAME_TAKEN"));
        // Mudar só a caixa do próprio nome não conflita consigo mesma.
        rename(owner, familyId, pix, "PIX").andExpect(status().isOk());
    }

    @Test
    void quemSaiTemAsIndividuaisArquivadasSoNaquelaFamilia() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dona");
        LoggedUser member = registerVerifiedUser("Membro");
        String familyId = createFamily(owner, "Família Matos");
        joinByLink(owner, member, familyId, "MEMBER");
        String personalId = personalWorkspaceOf(member);
        String debito = idOf(create(member, familyId, "Débito", "DEBIT", "INDIVIDUAL"));
        create(owner, familyId, "Pix casa", "PIX", "SHARED").andExpect(status().isCreated());
        create(member, personalId, "Pix pessoal", "PIX", "INDIVIDUAL").andExpect(status().isCreated());

        mvc.perform(as(member, delete("/api/v1/workspaces/" + familyId + "/members/" + member.id())))
                .andExpect(status().is2xxSuccessful());

        mvc.perform(as(owner, get(methodsOf(familyId))))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Pix casa"));
        mvc.perform(as(member, get(methodsOf(personalId))))
                .andExpect(jsonPath("$[*].name", hasItem("Pix pessoal")));

        PaymentMethod archived = paymentMethodRepository.findById(UUID.fromString(debito)).orElseThrow();
        assertThat(archived.getArchivedAt()).isNotNull();
        assertThat(archived.getId()).isEqualTo(UUID.fromString(debito));
    }

    @Test
    void ownerRemoveMemberEAsFormasDeleSomem() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dona");
        LoggedUser member = registerVerifiedUser("Membro");
        String familyId = createFamily(owner, "Família Rocha");
        joinByLink(owner, member, familyId, "MEMBER");
        create(member, familyId, "Débito", "DEBIT", "INDIVIDUAL").andExpect(status().isCreated());

        mvc.perform(as(owner, delete("/api/v1/workspaces/" + familyId + "/members/" + member.id())))
                .andExpect(status().is2xxSuccessful());
        mvc.perform(as(owner, get(methodsOf(familyId))))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void saidaDeQuemNaoTemFormasFuncionaNormalmente() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dona");
        LoggedUser member = registerVerifiedUser("Membro");
        LoggedUser viewer = registerVerifiedUser("Leitor");
        String familyId = createFamily(owner, "Família Pires");
        joinByLink(owner, member, familyId, "MEMBER");
        joinByLink(owner, viewer, familyId, "VIEWER");

        mvc.perform(as(member, delete("/api/v1/workspaces/" + familyId + "/members/" + member.id())))
                .andExpect(status().is2xxSuccessful());
        mvc.perform(as(owner, delete("/api/v1/workspaces/" + familyId + "/members/" + viewer.id())))
                .andExpect(status().is2xxSuccessful());
        mvc.perform(as(member, get(methodsOf(familyId)))).andExpect(status().isNotFound());
    }

    @Test
    void falhaAoArquivarDesfazASaida() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dona");
        LoggedUser member = registerVerifiedUser("Membro");
        String familyId = createFamily(owner, "Família Fantasma");
        joinByLink(owner, member, familyId, "MEMBER");
        create(member, familyId, "Débito", "DEBIT", "INDIVIDUAL").andExpect(status().isCreated());

        doThrow(new IllegalStateException("falha simulada")).when(paymentMethodRepository)
                .findByWorkspaceIdAndScopeAndOwnerUserIdAndArchivedAtIsNull(any(), any(), any());
        try {
            assertThatThrownBy(() -> mvc.perform(
                    as(member, delete("/api/v1/workspaces/" + familyId + "/members/" + member.id()))))
                    .hasRootCauseMessage("falha simulada");
        } finally {
            reset(paymentMethodRepository);
        }
        mvc.perform(as(member, get(methodsOf(familyId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItems("Débito")));
        mvc.perform(as(owner, get("/api/v1/workspaces/" + familyId)))
                .andExpect(jsonPath("$.members[*].userId", hasItem(member.id().toString())));
    }

    private ResultActions create(LoggedUser user, String workspaceId, String name, String type, String scope)
            throws Exception {
        return mvc.perform(as(user, json(post(methodsOf(workspaceId)), """
                {"name": "%s", "type": "%s", "scope": "%s"}
                """.formatted(name, type, scope))));
    }

    private ResultActions rename(LoggedUser user, String workspaceId, String id, String name) throws Exception {
        return mvc.perform(as(user, json(put(methodsOf(workspaceId) + "/" + id), """
                {"name": "%s"}
                """.formatted(name))));
    }

    private ResultActions archive(LoggedUser user, String workspaceId, String id) throws Exception {
        return mvc.perform(as(user, post(methodsOf(workspaceId) + "/" + id + "/archive")));
    }

    private static String idOf(ResultActions created) throws Exception {
        return JsonPath.read(created.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(),
                "$.id");
    }

    private static String methodsOf(String workspaceId) {
        return "/api/v1/workspaces/" + workspaceId + "/payment-methods";
    }

    private String personalWorkspaceOf(LoggedUser user) throws Exception {
        String list = mvc.perform(as(user, get("/api/v1/workspaces"))).andReturn().getResponse().getContentAsString();
        List<String> ids = JsonPath.read(list, "$[?(@.type == 'PERSONAL')].id");
        return ids.getFirst();
    }
}
