package io.github.alexisrodenas.mijote;

import io.github.alexisrodenas.mijote.ingredient.Aisle;
import io.github.alexisrodenas.mijote.ingredient.Allergen;
import io.github.alexisrodenas.mijote.ingredient.Dimension;
import io.github.alexisrodenas.mijote.ingredient.Ingredient;
import io.github.alexisrodenas.mijote.ingredient.IngredientCategory;
import io.github.alexisrodenas.mijote.ingredient.Unit;
import io.github.alexisrodenas.mijote.recipe.Recipe;
import io.github.alexisrodenas.mijote.recipe.RecipeIngredient;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.test.util.ReflectionTestUtils;

/** Builds ingredients and recipes in memory, with ids, for unit tests. */
public final class TestData {

    private static final AtomicLong IDS = new AtomicLong(1000);

    private TestData() {
    }

    public static Ingredient ingredient(String name, IngredientCategory category, Dimension dimension,
                                        Double gramsPerPiece, Double gramsPerMl, Allergen... allergens) {
        Ingredient ingredient = new Ingredient(name, Aisle.OTHER, category, dimension, gramsPerPiece, gramsPerMl,
                false, Set.of(allergens));
        ReflectionTestUtils.setField(ingredient, "id", IDS.incrementAndGet());
        return ingredient;
    }

    public static Ingredient staple(String name) {
        Ingredient ingredient = new Ingredient(name, Aisle.SPICES, IngredientCategory.CONDIMENT, Dimension.MASS,
                null, 1.0, true, Set.of());
        ReflectionTestUtils.setField(ingredient, "id", IDS.incrementAndGet());
        return ingredient;
    }

    public static RecipeBuilder recipe(String title) {
        return new RecipeBuilder(title);
    }

    public static final class RecipeBuilder {
        private final Recipe recipe;
        private final List<RecipeIngredient> lines = new ArrayList<>();

        private RecipeBuilder(String title) {
            recipe = new Recipe(null, title);
            recipe.setServings(4);
            ReflectionTestUtils.setField(recipe, "id", IDS.incrementAndGet());
        }

        public RecipeBuilder servings(int servings) {
            recipe.setServings(servings);
            return this;
        }

        public RecipeBuilder minutes(int prep, int cook) {
            recipe.setPrepMinutes(prep);
            recipe.setCookMinutes(cook);
            return this;
        }

        public RecipeBuilder with(Ingredient ingredient, double quantity, Unit unit) {
            lines.add(new RecipeIngredient(ingredient, BigDecimal.valueOf(quantity), unit, false));
            return this;
        }

        public RecipeBuilder optional(Ingredient ingredient, double quantity, Unit unit) {
            lines.add(new RecipeIngredient(ingredient, BigDecimal.valueOf(quantity), unit, true));
            return this;
        }

        public Recipe build() {
            recipe.replaceIngredients(lines);
            return recipe;
        }
    }
}
