package dev.samuelvbt.casulo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.samuelvbt.casulo.identity.api.EmailVerificationRequested;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Base dos testes de integração: aplicação Spring inteira, PostgreSQL real (Testcontainers)
 * e requisições HTTP simuladas pelo MockMvc. Só o envio de e-mail é um dublê (mock).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@RecordApplicationEvents
// O envio de e-mail é um mock; o health check de e-mail não tem um servidor real para testar.
@TestPropertySource(properties = "management.health.mail.enabled=false")
public abstract class IntegrationTest {

    protected static final String PASSWORD = "senha-forte-123";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ApplicationEvents events;

    @MockitoBean
    protected JavaMailSender mailSender;

    /** Cadastra, confirma o e-mail e entra. Cada chamada usa um e-mail novo. */
    protected LoggedUser registerVerifiedUser(String name) throws Exception {
        String email = name.toLowerCase().replace(' ', '.') + "+" + UUID.randomUUID() + "@teste.dev";
        register(name, email);
        verifyEmail(lastVerificationTokenFor(email));
        String tokens = login(email).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String accessToken = JsonPath.read(tokens, "$.accessToken");
        String refreshToken = JsonPath.read(tokens, "$.refreshToken");
        String me = mvc.perform(get("/api/v1/me").header("Authorization", "Bearer " + accessToken))
                .andReturn().getResponse().getContentAsString();
        return new LoggedUser(UUID.fromString(JsonPath.read(me, "$.id")), email, JsonPath.read(me, "$.publicCode"),
                accessToken, refreshToken);
    }

    protected ResultActions register(String name, String email) throws Exception {
        return mvc.perform(json(post("/api/v1/auth/register"), """
                {"name": "%s", "email": "%s", "password": "%s"}
                """.formatted(name, email, PASSWORD)));
    }

    protected ResultActions verifyEmail(String token) throws Exception {
        return mvc.perform(json(post("/api/v1/auth/verify-email"), """
                {"token": "%s"}
                """.formatted(token)));
    }

    protected ResultActions login(String email) throws Exception {
        return mvc.perform(json(post("/api/v1/auth/login"), """
                {"email": "%s", "password": "%s"}
                """.formatted(email, PASSWORD)));
    }

    /** Lê o token do evento que geraria o e-mail, como se a pessoa abrisse a caixa de entrada. */
    protected String lastVerificationTokenFor(String email) {
        return events.stream(EmailVerificationRequested.class)
                .filter(event -> event.email().equals(email))
                .reduce((first, second) -> second)
                .orElseThrow()
                .rawToken();
    }

    protected static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    protected static MockHttpServletRequestBuilder as(LoggedUser user, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + user.accessToken());
    }

    protected record LoggedUser(UUID id, String email, String publicCode, String accessToken, String refreshToken) {
    }
}
