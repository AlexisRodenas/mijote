package io.github.alexisrodenas.mijote.planner;

import io.github.alexisrodenas.mijote.ingredient.Allergen;
import io.github.alexisrodenas.mijote.ingredient.Diet;
import io.github.alexisrodenas.mijote.recipe.Recipe;
import io.github.alexisrodenas.mijote.recipe.RecipeIngredient;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Chooses the recipes of a week. Pure logic, without database, so it can be tested on its own.
 *
 * <p>Each round scores every allowed recipe and keeps the best one. The score mixes how much of the
 * recipe the pantry already covers, ingredients that expire soon, the community rating and variety.
 * The chosen recipe then "consumes" the simulated stock, so two recipes never count on the same
 * three tomatoes.
 */
public final class MealPlanner {

    /** Days before expiry from which an ingredient should be used first. */
    static final int EXPIRES_SOON_DAYS = 4;
    static final double DEFAULT_RATING = 3.0;

    public record Stock(double base, LocalDate expiresOn) {
    }

    public record Request(int meals, int servings, Diet diet, Set<Long> excludedIngredientIds,
                          Set<Allergen> allergens, Integer maxTotalMinutes, boolean preferStock, LocalDate today) {
    }

    public record Choice(Recipe recipe, double stockCoverage) {
    }

    private record Weights(double coverage, double expiry, double rating, double random) {
    }

    private static final Weights STOCK_FIRST = new Weights(0.60, 0.15, 0.20, 0.05);
    private static final Weights VARIETY_FIRST = new Weights(0.15, 0.05, 0.45, 0.35);
    private static final double SAME_RECIPE_PENALTY = 1.0;
    private static final double SAME_MAIN_INGREDIENT_PENALTY = 0.15;

    private MealPlanner() {
    }

    /** Recipes the user may eat, whatever their stock. */
    public static List<Recipe> allowed(List<Recipe> recipes, Request request) {
        return recipes.stream()
                .filter(r -> r.fits(request.diet()))
                .filter(r -> Collections.disjoint(r.allergens(), request.allergens()))
                .filter(r -> r.getIngredients().stream()
                        .filter(line -> !line.isOptional())
                        .noneMatch(line -> request.excludedIngredientIds().contains(line.getIngredient().getId())))
                .filter(r -> request.maxTotalMinutes() == null || r.totalMinutes() <= request.maxTotalMinutes())
                .toList();
    }

    public static List<Choice> plan(List<Recipe> recipes, Map<Long, Stock> pantry, Map<Long, Double> ratings,
                                    Request request, Random random) {
        List<Recipe> candidates = allowed(recipes, request);
        if (candidates.isEmpty()) {
            return List.of();
        }
        Weights weights = request.preferStock() ? STOCK_FIRST : VARIETY_FIRST;
        Map<Long, Stock> stock = new HashMap<>(pantry);
        List<Choice> chosen = new ArrayList<>();

        for (int round = 0; round < request.meals(); round++) {
            Recipe best = null;
            double bestScore = Double.NEGATIVE_INFINITY;
            for (Recipe recipe : candidates) {
                double score = weights.coverage() * coverage(recipe, stock, request.servings())
                        + weights.expiry() * expiringShare(recipe, stock, request.today())
                        + weights.rating() * ratings.getOrDefault(recipe.getId(), DEFAULT_RATING) / 5.0
                        + weights.random() * random.nextDouble()
                        - penalty(recipe, chosen);
                if (score > bestScore) {
                    bestScore = score;
                    best = recipe;
                }
            }
            chosen.add(new Choice(best, coverage(best, stock, request.servings())));
            consume(best, stock, request.servings());
        }
        return chosen;
    }

    /** Ingredients that count for the plan: required ones, salt and oil left aside. */
    static List<RecipeIngredient> counted(Recipe recipe) {
        return recipe.getIngredients().stream()
                .filter(line -> !line.isOptional() && !line.getIngredient().isStaple())
                .toList();
    }

    /** Share of the needed quantities already in stock, from 0 (nothing) to 1 (everything). */
    static double coverage(Recipe recipe, Map<Long, Stock> stock, int servings) {
        List<RecipeIngredient> lines = counted(recipe);
        if (lines.isEmpty()) {
            return 0;
        }
        double sum = 0;
        for (RecipeIngredient line : lines) {
            double needed = line.baseQuantityFor(recipe.getServings(), servings);
            Stock available = stock.get(line.getIngredient().getId());
            if (available != null && needed > 0) {
                sum += Math.min(1, available.base() / needed);
            }
        }
        return sum / lines.size();
    }

    /** Share of the recipe's ingredients that are in stock and expire soon. */
    static double expiringShare(Recipe recipe, Map<Long, Stock> stock, LocalDate today) {
        List<RecipeIngredient> lines = counted(recipe);
        if (lines.isEmpty()) {
            return 0;
        }
        LocalDate soon = today.plusDays(EXPIRES_SOON_DAYS);
        long expiring = lines.stream()
                .map(line -> stock.get(line.getIngredient().getId()))
                .filter(s -> s != null && s.base() > 0 && s.expiresOn() != null && !s.expiresOn().isAfter(soon))
                .count();
        return (double) expiring / lines.size();
    }

    private static double penalty(Recipe recipe, List<Choice> chosen) {
        double penalty = 0;
        Long main = mainIngredient(recipe);
        for (Choice choice : chosen) {
            if (choice.recipe().getId().equals(recipe.getId())) {
                penalty += SAME_RECIPE_PENALTY;
            } else if (main != null && main.equals(mainIngredient(choice.recipe()))) {
                penalty += SAME_MAIN_INGREDIENT_PENALTY;
            }
        }
        return penalty;
    }

    /** The first counted ingredient: recipes list their main ingredient first. */
    private static Long mainIngredient(Recipe recipe) {
        List<RecipeIngredient> lines = counted(recipe);
        return lines.isEmpty() ? null : lines.getFirst().getIngredient().getId();
    }

    private static void consume(Recipe recipe, Map<Long, Stock> stock, int servings) {
        for (RecipeIngredient line : counted(recipe)) {
            Long id = line.getIngredient().getId();
            Stock available = stock.get(id);
            if (available != null) {
                double left = Math.max(0, available.base() - line.baseQuantityFor(recipe.getServings(), servings));
                stock.put(id, new Stock(left, available.expiresOn()));
            }
        }
    }
}
