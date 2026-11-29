package io.github.alexisrodenas.mijote.planner;

import static io.github.alexisrodenas.mijote.TestData.ingredient;
import static io.github.alexisrodenas.mijote.TestData.recipe;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.alexisrodenas.mijote.ingredient.Allergen;
import io.github.alexisrodenas.mijote.ingredient.Diet;
import io.github.alexisrodenas.mijote.ingredient.Dimension;
import io.github.alexisrodenas.mijote.ingredient.Ingredient;
import io.github.alexisrodenas.mijote.ingredient.IngredientCategory;
import io.github.alexisrodenas.mijote.ingredient.Unit;
import io.github.alexisrodenas.mijote.planner.MealPlanner.Choice;
import io.github.alexisrodenas.mijote.planner.MealPlanner.Request;
import io.github.alexisrodenas.mijote.planner.MealPlanner.Stock;
import io.github.alexisrodenas.mijote.recipe.Recipe;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MealPlannerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 30);

    private final Ingredient chicken = ingredient("poulet", IngredientCategory.MEAT, Dimension.MASS, null, null);
    private final Ingredient salmon = ingredient("saumon", IngredientCategory.FISH, Dimension.MASS, null, null, Allergen.FISH);
    private final Ingredient zucchini = ingredient("courgette", IngredientCategory.VEGETABLE, Dimension.COUNT, 300.0, null);
    private final Ingredient pasta = ingredient("pâtes", IngredientCategory.CEREAL, Dimension.MASS, null, null, Allergen.GLUTEN);
    private final Ingredient rice = ingredient("riz", IngredientCategory.CEREAL, Dimension.MASS, null, null);
    private final Ingredient lentils = ingredient("lentilles", IngredientCategory.LEGUME, Dimension.MASS, null, null);

    private final Recipe chickenRice = recipe("poulet riz").with(chicken, 500, Unit.G).with(rice, 300, Unit.G).build();
    private final Recipe salmonPasta = recipe("saumon pâtes").with(salmon, 400, Unit.G).with(pasta, 400, Unit.G).build();
    private final Recipe zucchiniPasta = recipe("pâtes courgettes").with(zucchini, 3, Unit.PIECE).with(pasta, 400, Unit.G).build();
    private final Recipe lentilDahl = recipe("dahl").minutes(10, 40).with(lentils, 300, Unit.G).with(rice, 250, Unit.G).build();
    private final List<Recipe> all = List.of(chickenRice, salmonPasta, zucchiniPasta, lentilDahl);

    private Request request(int meals, Diet diet, boolean preferStock) {
        return new Request(meals, 4, diet, Set.of(), Set.of(), null, preferStock, TODAY);
    }

    @Test
    void dietAllergensExclusionsAndTimeLimitFilterTheRecipes() {
        assertThat(MealPlanner.allowed(all, request(4, Diet.VEGETARIAN, true)))
                .containsExactlyInAnyOrder(zucchiniPasta, lentilDahl);
        assertThat(MealPlanner.allowed(all, request(4, Diet.PESCATARIAN, true)))
                .doesNotContain(chickenRice).contains(salmonPasta);

        Request noGluten = new Request(4, 4, Diet.OMNIVORE, Set.of(), Set.of(Allergen.GLUTEN), null, true, TODAY);
        assertThat(MealPlanner.allowed(all, noGluten)).containsExactlyInAnyOrder(chickenRice, lentilDahl);

        Request noRiceUnder45 = new Request(4, 4, Diet.OMNIVORE, Set.of(rice.getId()), Set.of(), 45, true, TODAY);
        assertThat(MealPlanner.allowed(all, noRiceUnder45)).containsExactlyInAnyOrder(salmonPasta, zucchiniPasta);
    }

    @Test
    void preferStockPicksTheRecipeTheStockCovers() {
        Map<Long, Stock> pantry = Map.of(zucchini.getId(), new Stock(3, null), pasta.getId(), new Stock(500, null));

        List<Choice> week = MealPlanner.plan(all, pantry, Map.of(), request(1, Diet.OMNIVORE, true), new Random(1));

        assertThat(week).extracting(Choice::recipe).containsExactly(zucchiniPasta);
        assertThat(week.getFirst().stockCoverage()).isEqualTo(1.0);
    }

    @Test
    void ingredientsThatExpireSoonComeFirst() {
        // half of each recipe is in stock, but only the chicken expires tomorrow
        Map<Long, Stock> pantry = Map.of(
                chicken.getId(), new Stock(500, TODAY.plusDays(1)),
                salmon.getId(), new Stock(400, TODAY.plusDays(20)));

        List<Choice> week = MealPlanner.plan(all, pantry, Map.of(), request(1, Diet.OMNIVORE, true), new Random(1));

        assertThat(week).extracting(Choice::recipe).containsExactly(chickenRice);
    }

    @Test
    void theSameStockIsNotCountedTwice() {
        // enough pasta for one recipe only: the second pasta recipe must not count on it
        Map<Long, Stock> pantry = Map.of(pasta.getId(), new Stock(400, null), zucchini.getId(), new Stock(3, null));

        List<Choice> week = MealPlanner.plan(List.of(zucchiniPasta, salmonPasta), pantry, Map.of(),
                request(2, Diet.OMNIVORE, true), new Random(1));

        assertThat(week).extracting(Choice::recipe).containsExactly(zucchiniPasta, salmonPasta);
        assertThat(week.get(1).stockCoverage()).isZero();
    }

    @Test
    void aWeekDoesNotRepeatARecipeWhenThereIsChoice() {
        List<Choice> week = MealPlanner.plan(all, Map.of(), Map.of(), request(4, Diet.OMNIVORE, false), new Random(7));

        assertThat(week).extracting(Choice::recipe).containsExactlyInAnyOrderElementsOf(all);
    }

    @Test
    void theSameSeedGivesTheSameWeek() {
        Request request = request(3, Diet.OMNIVORE, false);
        List<Recipe> first = MealPlanner.plan(all, Map.of(), Map.of(), request, new Random(42)).stream().map(Choice::recipe).toList();
        List<Recipe> second = MealPlanner.plan(all, Map.of(), Map.of(), request, new Random(42)).stream().map(Choice::recipe).toList();

        assertThat(first).isEqualTo(second);
    }
}
