package io.github.alexisrodenas.mijote.planner;

import io.github.alexisrodenas.mijote.common.ApiExceptions.NotFoundException;
import io.github.alexisrodenas.mijote.ingredient.Aisle;
import io.github.alexisrodenas.mijote.ingredient.Ingredient;
import io.github.alexisrodenas.mijote.pantry.PantryItem;
import io.github.alexisrodenas.mijote.pantry.PantryRepository;
import io.github.alexisrodenas.mijote.pantry.PantryService;
import io.github.alexisrodenas.mijote.planner.MealPlanner.Choice;
import io.github.alexisrodenas.mijote.planner.MealPlanner.Stock;
import io.github.alexisrodenas.mijote.planner.PlanDtos.AisleGroup;
import io.github.alexisrodenas.mijote.planner.PlanDtos.GenerateRequest;
import io.github.alexisrodenas.mijote.planner.PlanDtos.Item;
import io.github.alexisrodenas.mijote.planner.PlanDtos.Meal;
import io.github.alexisrodenas.mijote.planner.PlanDtos.Plan;
import io.github.alexisrodenas.mijote.planner.PlanDtos.Shopping;
import io.github.alexisrodenas.mijote.recipe.RatingAverage;
import io.github.alexisrodenas.mijote.recipe.RatingRepository;
import io.github.alexisrodenas.mijote.recipe.Recipe;
import io.github.alexisrodenas.mijote.recipe.RecipeIngredient;
import io.github.alexisrodenas.mijote.recipe.RecipeRepository;
import io.github.alexisrodenas.mijote.user.Preferences;
import io.github.alexisrodenas.mijote.user.PreferencesRepository;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PlannerService {

    private final MealPlanRepository plans;
    private final RecipeRepository recipes;
    private final RatingRepository ratings;
    private final PreferencesRepository preferences;
    private final PantryRepository pantry;
    private final PantryService pantryService;
    private final Clock clock;

    public PlannerService(MealPlanRepository plans, RecipeRepository recipes, RatingRepository ratings,
                          PreferencesRepository preferences, PantryRepository pantry, PantryService pantryService,
                          Clock clock) {
        this.plans = plans;
        this.recipes = recipes;
        this.ratings = ratings;
        this.preferences = preferences;
        this.pantry = pantry;
        this.pantryService = pantryService;
        this.clock = clock;
    }

    /** Builds (or rebuilds) the plan of a week and its shopping list. */
    public Plan generate(long userId, GenerateRequest request) {
        Preferences prefs = preferences.findById(userId)
                .orElseThrow(() -> new NotFoundException("Preferences of user", userId));
        LocalDate today = LocalDate.now(clock);
        LocalDate weekStart = monday(request.weekStart() != null
                ? request.weekStart()
                : today.with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY)));
        int meals = request.meals() != null ? request.meals() : prefs.getMealsPerWeek();
        boolean preferStock = request.preferStock() != null ? request.preferStock() : prefs.isPreferStock();

        List<Recipe> plannable = recipes.findPlannableBy(userId);
        Map<Long, Double> averages = ratings.averages(plannable.stream().map(Recipe::getId).toList()).stream()
                .collect(Collectors.toMap(RatingAverage::recipeId, RatingAverage::average));
        Set<Long> excluded = prefs.getExcludedIngredients().stream().map(Ingredient::getId)
                .collect(Collectors.toSet());
        var plannerRequest = new MealPlanner.Request(meals, prefs.getHouseholdSize(), prefs.getDiet(), excluded,
                prefs.getAllergens(), prefs.getMaxTotalMinutes(), preferStock, today);
        Random random = request.seed() != null ? new Random(request.seed()) : new Random();
        List<Choice> choices = MealPlanner.plan(plannable, pantryStock(userId), averages, plannerRequest, random);
        if (choices.isEmpty()) {
            throw new IllegalArgumentException("No recipe matches your preferences: loosen the diet or the time limit");
        }

        plans.findByUserIdAndWeekStart(userId, weekStart).ifPresent(old -> {
            plans.delete(old);
            plans.flush();
        });
        MealPlan plan = new MealPlan(userId, weekStart, preferStock);
        List<Slot> slots = slots(weekStart, meals);
        for (int i = 0; i < choices.size(); i++) {
            plan.addMeal(new PlannedMeal(slots.get(i).day(), slots.get(i).slot(), choices.get(i).recipe(),
                    prefs.getHouseholdSize()));
        }
        refreshShopping(plan, userId);
        return toDto(plans.save(plan));
    }

    @Transactional(readOnly = true)
    public Plan get(long userId, LocalDate weekStart) {
        return toDto(plans.findByUserIdAndWeekStart(userId, monday(weekStart))
                .orElseThrow(() -> new NotFoundException("Plan of week", monday(weekStart))));
    }

    /** The plan of this week, or of next week if this one has none. */
    @Transactional(readOnly = true)
    public Plan current(long userId) {
        LocalDate thisWeek = monday(LocalDate.now(clock));
        return plans.findByUserIdAndWeekStart(userId, thisWeek)
                .or(() -> plans.findByUserIdAndWeekStart(userId, thisWeek.plusWeeks(1)))
                .map(this::toDto)
                .orElseThrow(() -> new NotFoundException("Plan of week", thisWeek));
    }

    /** Replaces the recipe of one meal and updates the shopping list. */
    public Plan swap(long userId, Long planId, Long mealId, Long recipeId) {
        MealPlan plan = owned(userId, planId);
        PlannedMeal meal = plan.getMeals().stream().filter(m -> m.getId().equals(mealId)).findFirst()
                .orElseThrow(() -> new NotFoundException("Meal", mealId));
        Recipe recipe = recipes.findById(recipeId)
                .filter(r -> r.getVisibility() == Recipe.Visibility.PUBLIC || r.isAuthoredBy(userId))
                .orElseThrow(() -> new NotFoundException("Recipe", recipeId));
        meal.setRecipe(recipe);
        refreshShopping(plan, userId);
        return toDto(plan);
    }

    /** Ticking an item means it was bought: it goes into the pantry (and back out when unticked). */
    public Plan check(long userId, Long planId, Long itemId, boolean checked) {
        MealPlan plan = owned(userId, planId);
        ShoppingItem item = plan.getShoppingItems().stream().filter(i -> i.getId().equals(itemId)).findFirst()
                .orElseThrow(() -> new NotFoundException("Shopping item", itemId));
        if (item.isChecked() != checked) {
            Long ingredientId = item.getIngredient().getId();
            if (checked) {
                pantryService.add(userId, ingredientId, item.getQuantity(), item.getUnit(), null);
            } else {
                pantryService.remove(userId, ingredientId, item.getQuantity(), item.getUnit());
            }
            item.setChecked(checked);
        }
        return toDto(plan);
    }

    /**
     * Recomputes what is missing. Ticked items were already bought (and are in the pantry):
     * they are left as they are.
     */
    private void refreshShopping(MealPlan plan, long userId) {
        Map<Long, Double> pantryBase = pantry.findByUserIdOrderByIngredientNameAsc(userId).stream()
                .collect(Collectors.toMap(i -> i.getIngredient().getId(), PantryItem::baseQuantity));
        List<ShoppingCalculator.Meal> meals = plan.getMeals().stream()
                .map(m -> new ShoppingCalculator.Meal(m.getRecipe(), m.getServings())).toList();
        Map<Long, Double> missing = new HashMap<>();
        Map<Long, Ingredient> ingredients = new HashMap<>();
        ShoppingCalculator.missing(meals, pantryBase).forEach((ingredient, quantity) -> {
            missing.put(ingredient.getId(), quantity);
            ingredients.put(ingredient.getId(), ingredient);
        });

        Map<Long, ShoppingItem> existing = plan.getShoppingItems().stream()
                .collect(Collectors.toMap(i -> i.getIngredient().getId(), Function.identity()));
        plan.getShoppingItems().removeIf(item -> !item.isChecked() && !missing.containsKey(item.getIngredient().getId()));
        missing.forEach((ingredientId, quantity) -> {
            ShoppingItem item = existing.get(ingredientId);
            if (item == null) {
                plan.addShoppingItem(new ShoppingItem(ingredients.get(ingredientId), quantity));
            } else if (!item.isChecked()) {
                item.setQuantity(quantity);
            }
        });
    }

    private Map<Long, Stock> pantryStock(long userId) {
        return pantry.findByUserIdOrderByIngredientNameAsc(userId).stream()
                .collect(Collectors.toMap(i -> i.getIngredient().getId(),
                        i -> new Stock(i.baseQuantity(), i.getExpiresOn())));
    }

    private MealPlan owned(long userId, Long planId) {
        return plans.findById(planId)
                .filter(p -> p.getUserId().equals(userId))
                .orElseThrow(() -> new NotFoundException("Plan", planId));
    }

    private Plan toDto(MealPlan plan) {
        // How much of each meal the current pantry covers, consuming it in the order of the week
        Map<Long, Stock> stock = new HashMap<>(pantryStock(plan.getUserId()));
        List<Meal> meals = new ArrayList<>();
        for (PlannedMeal meal : plan.getMeals()) {
            Recipe recipe = meal.getRecipe();
            List<RecipeIngredient> counted = MealPlanner.counted(recipe);
            int fromStock = 0;
            for (RecipeIngredient line : counted) {
                double needed = line.baseQuantityFor(recipe.getServings(), meal.getServings());
                Stock available = stock.get(line.getIngredient().getId());
                if (available != null && available.base() >= needed - 0.001) {
                    fromStock++;
                }
                if (available != null) {
                    stock.put(line.getIngredient().getId(),
                            new Stock(Math.max(0, available.base() - needed), available.expiresOn()));
                }
            }
            meals.add(new Meal(meal.getId(), meal.getDay(), meal.getSlot(), recipe.getId(), recipe.getTitle(),
                    recipe.totalMinutes(), meal.getServings(), fromStock, counted.size()));
        }

        Map<Aisle, List<Item>> byAisle = new EnumMap<>(Aisle.class);
        plan.getShoppingItems().stream()
                .sorted(Comparator.comparing(i -> i.getIngredient().getName()))
                .forEach(i -> byAisle.computeIfAbsent(i.getIngredient().getAisle(), a -> new ArrayList<>())
                        .add(new Item(i.getId(), i.getIngredient().getId(), i.getIngredient().getName(),
                                i.getQuantity(), i.getUnit(), i.isChecked())));
        List<AisleGroup> aisles = byAisle.entrySet().stream()
                .map(e -> new AisleGroup(e.getKey(), e.getValue())).toList();
        int checked = (int) plan.getShoppingItems().stream().filter(ShoppingItem::isChecked).count();
        return new Plan(plan.getId(), plan.getWeekStart(), plan.isPreferStock(), meals,
                new Shopping(aisles, plan.getShoppingItems().size(), checked));
    }

    record Slot(LocalDate day, PlannedMeal.Slot slot) {
    }

    /** Dinners first, then lunches when there are more than seven meals, in the order of the week. */
    static List<Slot> slots(LocalDate weekStart, int meals) {
        List<Slot> slots = new ArrayList<>();
        for (int i = 0; i < Math.min(meals, 7); i++) {
            slots.add(new Slot(weekStart.plusDays(i), PlannedMeal.Slot.DINNER));
        }
        for (int i = 0; i < meals - 7; i++) {
            slots.add(new Slot(weekStart.plusDays(i), PlannedMeal.Slot.LUNCH));
        }
        slots.sort(Comparator.comparing(Slot::day).thenComparing(s -> s.slot() == PlannedMeal.Slot.LUNCH ? 0 : 1));
        return slots;
    }

    private static LocalDate monday(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
}
