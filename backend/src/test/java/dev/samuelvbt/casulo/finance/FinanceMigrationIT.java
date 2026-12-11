package dev.samuelvbt.casulo.finance;

import static org.assertj.core.api.Assertions.assertThat;

import dev.samuelvbt.casulo.IntegrationTest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** A V3 dá as 16 categorias padrão aos espaços que já existiam no épico 1. */
class FinanceMigrationIT extends IntegrationTest {

    @Autowired
    private PostgreSQLContainer postgres;

    @Test
    void espacosExistentesGanhamAsDezesseisCategorias() throws Exception {
        String database = "migration_" + UUID.randomUUID().toString().replace("-", "");
        try (Connection admin = connect(postgres.getJdbcUrl()); Statement statement = admin.createStatement()) {
            statement.execute("CREATE DATABASE " + database);
        }
        String url = postgres.getJdbcUrl().replaceFirst("/[^/?]+(\\?|$)", "/" + database + "$1");

        flyway(url, "2").migrate();

        UUID userId = UUID.randomUUID();
        UUID personal = UUID.randomUUID();
        UUID family = UUID.randomUUID();
        try (Connection connection = connect(url); Statement statement = connection.createStatement()) {
            statement.execute("""
                    INSERT INTO identity.users (id, version, name, email, password_hash, public_code, created_at, updated_at)
                    VALUES ('%s', 0, 'Ana', 'ana@teste.dev', 'x', 'ABC123', now(), now())""".formatted(userId));
            statement.execute("""
                    INSERT INTO workspace.workspaces (id, version, name, type, owner_user_id, created_at, updated_at)
                    VALUES ('%s', 0, 'Pessoal', 'PERSONAL', '%s', now(), now()),
                           ('%s', 0, 'Família', 'FAMILY', '%s', now(), now())""".formatted(personal, userId, family, userId));
        }

        flyway(url, null).migrate();

        try (Connection connection = connect(url); Statement statement = connection.createStatement()) {
            for (UUID workspaceId : new UUID[] {personal, family}) {
                ResultSet result = statement.executeQuery("""
                        SELECT count(*), count(*) FILTER (WHERE budget_amount = 0 AND budget_currency = 'BRL')
                        FROM finance.categories WHERE workspace_id = '%s'""".formatted(workspaceId));
                result.next();
                assertThat(result.getInt(1)).isEqualTo(16);
                assertThat(result.getInt(2)).isEqualTo(16);
            }
        }
    }

    private Flyway flyway(String url, String target) {
        var config = Flyway.configure().dataSource(url, postgres.getUsername(), postgres.getPassword());
        if (target != null) {
            config.target(target);
        }
        return config.load();
    }

    private Connection connect(String url) throws Exception {
        return DriverManager.getConnection(url, postgres.getUsername(), postgres.getPassword());
    }
}
