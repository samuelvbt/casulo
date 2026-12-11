package dev.samuelvbt.casulo.finance.application;

import dev.samuelvbt.casulo.finance.domain.Category;
import dev.samuelvbt.casulo.shared.web.MoneyPayload;
import java.util.UUID;

public record CategoryView(UUID id, String name, String color, MoneyPayload monthlyBudget) {

    static CategoryView of(Category category) {
        return new CategoryView(category.getId(), category.getName(), category.getColor(),
                MoneyPayload.from(category.getMonthlyBudget()));
    }
}
