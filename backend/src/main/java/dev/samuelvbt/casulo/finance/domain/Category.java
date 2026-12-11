package dev.samuelvbt.casulo.finance.domain;

import dev.samuelvbt.casulo.shared.domain.BaseEntity;
import dev.samuelvbt.casulo.shared.domain.Money;
import dev.samuelvbt.casulo.shared.error.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.Currency;
import java.util.Locale;
import java.util.UUID;

/**
 * Categoria de gasto de um espaço, com cor e orçamento mensal.
 *
 * <p>O espaço é só um {@code workspaceId}: o módulo finance não conhece as entidades de workspace.
 * Categorias não são apagadas, só arquivadas.
 */
@Entity
@Table(schema = "finance", name = "categories")
public class Category extends BaseEntity {

    @Column(name = "workspace_id", nullable = false, updatable = false)
    private UUID workspaceId;

    @Column(nullable = false, length = 60)
    private String name;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, length = 7)
    private String color;

    @Column(name = "budget_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal budgetAmount;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "budget_currency", nullable = false, length = 3)
    private String budgetCurrency;

    @Column(name = "archived_at")
    private Instant archivedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Category() {
    }

    public Category(UUID workspaceId, String name, String color, Money monthlyBudget) {
        this.workspaceId = workspaceId;
        rename(name);
        recolor(color);
        changeBudget(monthlyBudget);
    }

    public void rename(String newName) {
        this.name = newName.strip();
    }

    public void recolor(String newColor) {
        this.color = newColor.toUpperCase(Locale.ROOT);
    }

    public void changeBudget(Money newBudget) {
        if (newBudget.isNegative()) {
            throw DomainException.badRequest("NEGATIVE_BUDGET", "O orçamento não pode ser negativo.");
        }
        this.budgetAmount = newBudget.amount();
        this.budgetCurrency = newBudget.currency().getCurrencyCode();
    }

    public void archive(Instant when) {
        if (archivedAt == null) {
            archivedAt = when;
        }
    }

    public boolean isArchived() {
        return archivedAt != null;
    }

    @PrePersist
    @PreUpdate
    void touchUpdatedAt() {
        updatedAt = Instant.now();
    }

    public UUID getWorkspaceId() {
        return workspaceId;
    }

    public String getName() {
        return name;
    }

    public String getColor() {
        return color;
    }

    public Money getMonthlyBudget() {
        return Money.of(budgetAmount, Currency.getInstance(budgetCurrency.strip()));
    }

    public Instant getArchivedAt() {
        return archivedAt;
    }
}
