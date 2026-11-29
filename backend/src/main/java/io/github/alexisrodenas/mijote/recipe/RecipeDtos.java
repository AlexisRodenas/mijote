package io.github.alexisrodenas.mijote.recipe;

import io.github.alexisrodenas.mijote.ingredient.Aisle;
import io.github.alexisrodenas.mijote.ingredient.Allergen;
import io.github.alexisrodenas.mijote.ingredient.Diet;
import io.github.alexisrodenas.mijote.ingredient.Unit;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/** What the recipe endpoints receive and return. */
public final class RecipeDtos {

    private RecipeDtos() {
    }

    public record Summary(Long id, String title, String description, int servings, int totalMinutes,
                          Recipe.Difficulty difficulty, Recipe.Cost cost, Set<String> tags, String author,
                          Double averageRating, long ratingCount, Recipe.Visibility visibility, boolean mine) {
    }

    public record Detail(Long id, String title, String description, int servings, int prepMinutes, int cookMinutes,
                         Recipe.Difficulty difficulty, Recipe.Cost cost, Recipe.Visibility visibility,
                         Set<String> tags, String author, boolean mine, Double averageRating, long ratingCount,
                         List<Line> ingredients, List<String> steps, Set<Allergen> allergens, List<Diet> diets) {
    }

    public record Line(Long ingredientId, String name, BigDecimal quantity, Unit unit, boolean optional, Aisle aisle) {
    }

    public record Request(@NotBlank @Size(max = 120) String title,
                          @Size(max = 1000) String description,
                          @Min(1) @Max(20) int servings,
                          @Min(0) @Max(1440) int prepMinutes,
                          @Min(0) @Max(1440) int cookMinutes,
                          @NotNull Recipe.Difficulty difficulty,
                          @NotNull Recipe.Cost cost,
                          @NotNull Recipe.Visibility visibility,
                          @NotEmpty @Size(max = 40) List<@Valid IngredientLine> ingredients,
                          @NotEmpty @Size(max = 30) List<@NotBlank @Size(max = 2000) String> steps,
                          @Size(max = 10) Set<@NotBlank @Size(max = 40) String> tags) {
    }

    public record IngredientLine(@NotNull Long ingredientId,
                                 @NotNull @Positive @DecimalMax("100000") BigDecimal quantity,
                                 @NotNull Unit unit,
                                 boolean optional) {
    }

    public record RatingRequest(@Min(1) @Max(5) int stars, @Size(max = 1000) String comment) {
    }

    public record Page<T>(List<T> items, int page, int size, long totalItems, int totalPages) {
    }
}
