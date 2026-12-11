package dev.samuelvbt.casulo.finance.web;

import dev.samuelvbt.casulo.shared.web.MoneyPayload;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class CategoryRequests {

    private CategoryRequests() {
    }

    /** Usado para criar e para editar (PUT: os três campos sempre vêm). */
    public record CategoryRequest(
            @NotBlank @Size(max = 60) String name,
            @NotNull @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "use o formato #RRGGBB") String color,
            @NotNull @Valid MoneyPayload monthlyBudget) {
    }
}
