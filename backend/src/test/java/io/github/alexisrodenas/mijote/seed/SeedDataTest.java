package io.github.alexisrodenas.mijote.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import io.github.alexisrodenas.mijote.ingredient.Diet;
import io.github.alexisrodenas.mijote.ingredient.Ingredient;
import io.github.alexisrodenas.mijote.recipe.Recipe;
import io.github.alexisrodenas.mijote.seed.SeedData.IngredientSeed;
import io.github.alexisrodenas.mijote.seed.SeedData.RecipeSeed;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** The provided data must be valid before it ever reaches a database. */
class SeedDataTest {

    private final SeedData seedData = new SeedData(JsonMapper.builder().build(), null, null);
    private final List<IngredientSeed> ingredientSeeds = seedData.readIngredients();
    private final List<RecipeSeed> recipeSeeds = seedData.readRecipes();

    private final Map<String, Ingredient> ingredients = ingredientSeeds.stream()
            .map(s -> new Ingredient(s.name(), s.aisle(), s.category(), s.dimension(), s.gramsPerPiece(),
                    s.gramsPerMl(), s.isStaple(), s.allergens() == null ? Set.of() : s.allergens()))
            .collect(Collectors.toMap(i -> i.getName().toLowerCase(Locale.ROOT), Function.identity()));

    @Test
    void ingredientNamesAreUnique() {
        assertThat(ingredients).hasSameSizeAs(ingredientSeeds);
    }

    @Test
    void everyRecipeUsesKnownIngredientsWithPossibleUnits() {
        for (RecipeSeed seed : recipeSeeds) {
            assertThatCode(() -> SeedData.toRecipe(seed, ingredients)).as(seed.title()).doesNotThrowAnyException();
        }
    }

    @Test
    void everyRecipeIsComplete() {
        assertThat(recipeSeeds).allSatisfy(seed -> {
            assertThat(seed.servings()).as(seed.title()).isPositive();
            assertThat(seed.steps()).as(seed.title()).isNotEmpty();
            assertThat(seed.ingredients()).as(seed.title()).isNotEmpty();
        });
        assertThat(recipeSeeds).extracting(RecipeSeed::title).doesNotHaveDuplicates();
    }

    @Test
    void everyDietHasSeveralRecipes() {
        List<Recipe> recipes = recipeSeeds.stream().map(seed -> SeedData.toRecipe(seed, ingredients)).toList();
        for (Diet diet : Diet.values()) {
            assertThat(recipes.stream().filter(r -> r.fits(diet)).count()).as(diet.name()).isGreaterThanOrEqualTo(5);
        }
    }
}
