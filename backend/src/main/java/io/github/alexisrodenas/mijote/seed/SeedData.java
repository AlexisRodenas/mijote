package io.github.alexisrodenas.mijote.seed;

import io.github.alexisrodenas.mijote.ingredient.Aisle;
import io.github.alexisrodenas.mijote.ingredient.Allergen;
import io.github.alexisrodenas.mijote.ingredient.Dimension;
import io.github.alexisrodenas.mijote.ingredient.Ingredient;
import io.github.alexisrodenas.mijote.ingredient.IngredientCategory;
import io.github.alexisrodenas.mijote.ingredient.IngredientRepository;
import io.github.alexisrodenas.mijote.ingredient.Unit;
import io.github.alexisrodenas.mijote.recipe.Recipe;
import io.github.alexisrodenas.mijote.recipe.RecipeIngredient;
import io.github.alexisrodenas.mijote.recipe.RecipeRepository;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Loads the ingredients and the recipes provided with the application (src/main/resources/seed).
 * Only what is missing is inserted, so it can run at every start.
 */
@Service
public class SeedData {

    private static final Logger log = LoggerFactory.getLogger(SeedData.class);

    /** {@code staple} and {@code allergens} may be left out of the JSON. */
    public record IngredientSeed(String name, Aisle aisle, IngredientCategory category, Dimension dimension,
                                 Double gramsPerPiece, Double gramsPerMl, Boolean staple, Set<Allergen> allergens) {

        public boolean isStaple() {
            return Boolean.TRUE.equals(staple);
        }
    }

    /** Ingredient lines are written [name, quantity, unit] or [name, quantity, unit, true] when optional. */
    public record RecipeSeed(String title, String description, int servings, int prepMinutes, int cookMinutes,
                             Recipe.Difficulty difficulty, Recipe.Cost cost, List<String> tags,
                             List<List<Object>> ingredients, List<String> steps) {
    }

    private final JsonMapper json;
    private final IngredientRepository ingredients;
    private final RecipeRepository recipes;

    public SeedData(JsonMapper json, IngredientRepository ingredients, RecipeRepository recipes) {
        this.json = json;
        this.ingredients = ingredients;
        this.recipes = recipes;
    }

    @Transactional
    public void load() {
        int newIngredients = 0;
        for (IngredientSeed seed : readIngredients()) {
            if (ingredients.findByNameIgnoreCase(seed.name()).isEmpty()) {
                ingredients.save(new Ingredient(seed.name(), seed.aisle(), seed.category(), seed.dimension(),
                        seed.gramsPerPiece(), seed.gramsPerMl(), seed.isStaple(),
                        seed.allergens() == null ? Set.of() : seed.allergens()));
                newIngredients++;
            }
        }
        Map<String, Ingredient> byName = ingredients.findAll().stream()
                .collect(Collectors.toMap(i -> key(i.getName()), Function.identity()));

        int newRecipes = 0;
        for (RecipeSeed seed : readRecipes()) {
            if (!recipes.existsByTitleIgnoreCaseAndAuthorIsNull(seed.title())) {
                recipes.save(toRecipe(seed, byName));
                newRecipes++;
            }
        }
        log.info("Seed data: {} new ingredients, {} new recipes", newIngredients, newRecipes);
    }

    public List<IngredientSeed> readIngredients() {
        return read("seed/ingredients.json", new TypeReference<>() {
        });
    }

    public List<RecipeSeed> readRecipes() {
        return read("seed/recipes.json", new TypeReference<>() {
        });
    }

    /** Builds a team recipe (no author); fails on an unknown ingredient or an impossible unit. */
    public static Recipe toRecipe(RecipeSeed seed, Map<String, Ingredient> ingredientsByName) {
        Recipe recipe = new Recipe(null, seed.title());
        recipe.setDescription(seed.description());
        recipe.setServings(seed.servings());
        recipe.setPrepMinutes(seed.prepMinutes());
        recipe.setCookMinutes(seed.cookMinutes());
        recipe.setDifficulty(seed.difficulty());
        recipe.setCost(seed.cost());
        recipe.replaceIngredients(seed.ingredients().stream().map(line -> {
            String name = (String) line.get(0);
            Ingredient ingredient = ingredientsByName.get(key(name));
            if (ingredient == null) {
                throw new IllegalStateException("Recipe '%s' uses an unknown ingredient: %s".formatted(seed.title(), name));
            }
            BigDecimal quantity = new BigDecimal(line.get(1).toString());
            Unit unit = Unit.valueOf((String) line.get(2));
            boolean optional = line.size() > 3 && Boolean.TRUE.equals(line.get(3));
            return new RecipeIngredient(ingredient, quantity, unit, optional);
        }).toList());
        recipe.getSteps().addAll(seed.steps());
        seed.tags().forEach(tag -> recipe.getTags().add(tag.toLowerCase(Locale.ROOT)));
        return recipe;
    }

    private static String key(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    private <T> T read(String path, TypeReference<T> type) {
        try (InputStream in = new ClassPathResource(path).getInputStream()) {
            return json.readValue(in, type);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + path, e);
        }
    }
}
