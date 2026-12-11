package dev.samuelvbt.casulo.finance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.samuelvbt.casulo.finance.domain.CategoryRepository;
import dev.samuelvbt.casulo.workspace.WorkspaceIntegrationTest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;

class CategoryFlowIT extends WorkspaceIntegrationTest {

    @MockitoSpyBean
    private CategoryRepository categoryRepository;

    @Test
    void contaNovaEFamiliaNovaNascemComAsDezesseisPadrao() throws Exception {
        LoggedUser ana = registerVerifiedUser("Ana");
        String personalId = personalWorkspaceOf(ana);
        String familyId = createFamily(ana, "Família Silva");

        for (String workspaceId : List.of(personalId, familyId)) {
            mvc.perform(as(ana, get(categoriesOf(workspaceId))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(16)))
                    .andExpect(jsonPath("$[*].name", hasItem("Mercado")))
                    .andExpect(jsonPath("$[*].monthlyBudget.amount", not(hasItem(not(0.0)))))
                    .andExpect(jsonPath("$[0].monthlyBudget.currency").value("BRL"))
                    .andExpect(jsonPath("$[0].color").exists());
        }
    }

    @Test
    void falhaNaCopiaDesfazACriacaoDoEspaco() throws Exception {
        LoggedUser ana = registerVerifiedUser("Ana");
        doThrow(new IllegalStateException("falha simulada")).when(categoryRepository).saveAll(any());
        try {
            assertThatThrownBy(() -> mvc.perform(as(ana, json(post("/api/v1/workspaces"), """
                    {"name": "Família Fantasma"}
                    """))));
        } finally {
            reset(categoryRepository);
        }
        String list = mvc.perform(as(ana, get("/api/v1/workspaces"))).andReturn().getResponse().getContentAsString();
        assertThat(list).doesNotContain("Família Fantasma");
    }

    @Test
    void adminCriaOwnerEditaEArquiva() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dona");
        LoggedUser admin = registerVerifiedUser("Admin");
        String familyId = createFamily(owner, "Família Souza");
        joinByLink(owner, admin, familyId, "ADMIN");

        String created = create(admin, familyId, "Escola", "#123abc", "450.00", "BRL")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/categories/")))
                .andExpect(jsonPath("$.color").value("#123ABC"))
                .andExpect(jsonPath("$.monthlyBudget.amount").value(450.0))
                .andReturn().getResponse().getContentAsString();
        String categoryId = JsonPath.read(created, "$.id");

        mvc.perform(as(owner, get(categoriesOf(familyId))))
                .andExpect(jsonPath("$", hasSize(17)))
                .andExpect(jsonPath("$[*].name", hasItem("Escola")));

        mvc.perform(as(owner, json(put(categoriesOf(familyId) + "/" + categoryId), body("Escola", "#123ABC", "500.00", "BRL"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyBudget.amount").value(500.0));

        mvc.perform(as(owner, post(categoriesOf(familyId) + "/" + categoryId + "/archive")))
                .andExpect(status().isNoContent());
        mvc.perform(as(owner, get(categoriesOf(familyId))))
                .andExpect(jsonPath("$", hasSize(16)))
                .andExpect(jsonPath("$[*].name", not(hasItem("Escola"))));
        mvc.perform(as(owner, post(categoriesOf(familyId) + "/" + categoryId + "/archive")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));

        // Com a antiga arquivada, o nome volta a ficar livre.
        create(owner, familyId, "Escola", "#123ABC", "1.00", "BRL").andExpect(status().isCreated());
    }

    @Test
    void memberEViewerNaoEscrevemMasViewerLista() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dona");
        LoggedUser member = registerVerifiedUser("Membro");
        LoggedUser viewer = registerVerifiedUser("Leitor");
        String familyId = createFamily(owner, "Família Lima");
        joinByLink(owner, member, familyId, "MEMBER");
        joinByLink(owner, viewer, familyId, "VIEWER");
        String mercadoId = idOf(owner, familyId, "Mercado");

        mvc.perform(as(viewer, get(categoriesOf(familyId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(16)))
                .andExpect(jsonPath("$[0].id").exists())
                .andExpect(jsonPath("$[0].name").exists())
                .andExpect(jsonPath("$[0].color").exists())
                .andExpect(jsonPath("$[0].monthlyBudget.amount").exists())
                .andExpect(jsonPath("$[0].monthlyBudget.currency").value("BRL"));

        for (LoggedUser user : List.of(member, viewer)) {
            create(user, familyId, "Escola", "#123ABC", "10.00", "BRL")
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("PERMISSION_DENIED"));
            mvc.perform(as(user, json(put(categoriesOf(familyId) + "/" + mercadoId), body("Feira", "#000000", "1.00", "BRL"))))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("PERMISSION_DENIED"));
            mvc.perform(as(user, post(categoriesOf(familyId) + "/" + mercadoId + "/archive")))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("PERMISSION_DENIED"));
        }

        mvc.perform(as(owner, get(categoriesOf(familyId))))
                .andExpect(jsonPath("$", hasSize(16)))
                .andExpect(jsonPath("$[*].name", hasItem("Mercado")))
                .andExpect(jsonPath("$[*].name", not(hasItem("Escola"))));
    }

    @Test
    void naoMembroRecebe404EmTodasAsRotas() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dona");
        LoggedUser stranger = registerVerifiedUser("Estranho");
        String familyId = createFamily(owner, "Família Reis");
        String mercadoId = idOf(owner, familyId, "Mercado");

        List<ResultActions> attempts = List.of(
                mvc.perform(as(stranger, get(categoriesOf(familyId)))),
                create(stranger, familyId, "Escola", "#123ABC", "10.00", "BRL"),
                mvc.perform(as(stranger, json(put(categoriesOf(familyId) + "/" + mercadoId), body("X", "#000000", "1.00", "BRL")))),
                mvc.perform(as(stranger, post(categoriesOf(familyId) + "/" + mercadoId + "/archive"))));
        for (ResultActions attempt : attempts) {
            attempt.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("WORKSPACE_NOT_FOUND"));
        }
    }

    @Test
    void categoriaDeOutroEspacoNaoEncontrada() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dona");
        String familyA = createFamily(owner, "Família A");
        String familyB = createFamily(owner, "Família B");
        String mercadoDeB = idOf(owner, familyB, "Mercado");

        mvc.perform(as(owner, post(categoriesOf(familyA) + "/" + mercadoDeB + "/archive")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
    }

    @Test
    void validacoes() throws Exception {
        LoggedUser owner = registerVerifiedUser("Dona");
        String familyId = createFamily(owner, "Família Costa");

        create(owner, familyId, "Escola", "#123ABC", "10.00", "USD")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_CURRENCY"));
        create(owner, familyId, "Escola", "azul", "10.00", "BRL")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("color"));
        create(owner, familyId, "Escola", "#123ABC", "-1.00", "BRL")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("NEGATIVE_BUDGET"));
        create(owner, familyId, "Escola", "#123ABC", "10.001", "BRL")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_AMOUNT"));
        create(owner, familyId, "mercado", "#123ABC", "10.00", "BRL")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CATEGORY_NAME_TAKEN"));

        String lazerId = idOf(owner, familyId, "Lazer");
        mvc.perform(as(owner, json(put(categoriesOf(familyId) + "/" + lazerId), body("MERCADO", "#123ABC", "1.00", "BRL"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CATEGORY_NAME_TAKEN"));
        // Mudar só a caixa do próprio nome não conflita consigo mesma.
        mvc.perform(as(owner, json(put(categoriesOf(familyId) + "/" + lazerId), body("LAZER", "#123ABC", "1.00", "BRL"))))
                .andExpect(status().isOk());

        mvc.perform(as(owner, get(categoriesOf(familyId)))).andExpect(jsonPath("$", hasSize(16)));
    }

    private ResultActions create(LoggedUser user, String workspaceId, String name, String color, String amount,
                                 String currency) throws Exception {
        return mvc.perform(as(user, json(post(categoriesOf(workspaceId)), body(name, color, amount, currency))));
    }

    private static String body(String name, String color, String amount, String currency) {
        return """
                {"name": "%s", "color": "%s", "monthlyBudget": {"amount": %s, "currency": "%s"}}
                """.formatted(name, color, amount, currency);
    }

    private static String categoriesOf(String workspaceId) {
        return "/api/v1/workspaces/" + workspaceId + "/categories";
    }

    private String idOf(LoggedUser user, String workspaceId, String name) throws Exception {
        String list = mvc.perform(as(user, get(categoriesOf(workspaceId)))).andReturn().getResponse().getContentAsString();
        List<String> ids = JsonPath.read(list, "$[?(@.name == '" + name + "')].id");
        return ids.getFirst();
    }

    private String personalWorkspaceOf(LoggedUser user) throws Exception {
        String list = mvc.perform(as(user, get("/api/v1/workspaces"))).andReturn().getResponse().getContentAsString();
        List<String> ids = JsonPath.read(list, "$[?(@.type == 'PERSONAL')].id");
        return ids.getFirst();
    }
}
