package io.github.alexisrodenas.mijote.planner;

import io.github.alexisrodenas.mijote.ingredient.Dimension;
import io.github.alexisrodenas.mijote.ingredient.Ingredient;
import io.github.alexisrodenas.mijote.recipe.Recipe;
import io.github.alexisrodenas.mijote.recipe.RecipeIngredient;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What to buy for a set of meals: everything they need minus what is already in the pantry. */
public final class ShoppingCalculator {

    public record Meal(Recipe recipe, int servings) {
    }

    private ShoppingCalculator() {
    }

    /** Total need of each ingredient in base units, salt and oil left aside. */
    public static Map<Ingredient, Double> needs(List<Meal> meals) {
        Map<Ingredient, Double> needs = new LinkedHashMap<>();
        for (Meal meal : meals) {
            for (RecipeIngredient line : meal.recipe().getIngredients()) {
                if (line.isOptional() || line.getIngredient().isStaple()) {
                    continue;
                }
                needs.merge(line.getIngredient(), line.baseQuantityFor(meal.recipe().getServings(), meal.servings()),
                        Double::sum);
            }
        }
        return needs;
    }

    /** Quantities missing from the pantry, rounded up to amounts you can buy. */
    public static Map<Ingredient, Double> missing(List<Meal> meals, Map<Long, Double> pantryBase) {
        Map<Ingredient, Double> missing = new LinkedHashMap<>();
        needs(meals).forEach((ingredient, need) -> {
            double left = need - pantryBase.getOrDefault(ingredient.getId(), 0.0);
            if (left > 0.001) {
                missing.put(ingredient, roundUp(left, ingredient.getDimension()));
            }
        });
        return missing;
    }

    /** Whole pieces; grams and millilitres to the next 10 (or 5 for small amounts). */
    static double roundUp(double amount, Dimension dimension) {
        if (dimension == Dimension.COUNT) {
            return Math.ceil(amount - 0.001);
        }
        double step = amount < 50 ? 5 : 10;
        return Math.ceil(amount / step - 0.001) * step;
    }
}
