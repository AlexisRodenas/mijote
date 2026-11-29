package io.github.alexisrodenas.mijote.planner;

import io.github.alexisrodenas.mijote.ingredient.Aisle;
import io.github.alexisrodenas.mijote.ingredient.Unit;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class PlanDtos {

    private PlanDtos() {
    }

    /** Every field is optional: missing ones come from the user's preferences. */
    public record GenerateRequest(LocalDate weekStart,
                                  @Min(1) @Max(14) Integer meals,
                                  Boolean preferStock,
                                  Long seed) {
    }

    public record SwapRequest(@NotNull Long recipeId) {
    }

    public record CheckRequest(boolean checked) {
    }

    public record Plan(Long id, LocalDate weekStart, boolean preferStock, List<Meal> meals, Shopping shopping) {
    }

    /** {@code fromStock}: how many of the recipe's ingredients the pantry already covers, out of {@code counted}. */
    public record Meal(Long id, LocalDate day, PlannedMeal.Slot slot, Long recipeId, String title, int totalMinutes,
                       int servings, int fromStock, int counted) {
    }

    public record Shopping(List<AisleGroup> aisles, int total, int checked) {
    }

    public record AisleGroup(Aisle aisle, List<Item> items) {
    }

    public record Item(Long id, Long ingredientId, String name, BigDecimal quantity, Unit unit, boolean checked) {
    }
}
