package io.github.alexisrodenas.mijote.planner;

import static io.github.alexisrodenas.mijote.TestData.ingredient;
import static io.github.alexisrodenas.mijote.TestData.recipe;
import static io.github.alexisrodenas.mijote.TestData.staple;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import io.github.alexisrodenas.mijote.ingredient.Dimension;
import io.github.alexisrodenas.mijote.ingredient.Ingredient;
import io.github.alexisrodenas.mijote.ingredient.IngredientCategory;
import io.github.alexisrodenas.mijote.ingredient.Unit;
import io.github.alexisrodenas.mijote.planner.ShoppingCalculator.Meal;
import io.github.alexisrodenas.mijote.recipe.Recipe;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ShoppingCalculatorTest {

    private final Ingredient onion = ingredient("oignon", IngredientCategory.VEGETABLE, Dimension.COUNT, 110.0, null);
    private final Ingredient pasta = ingredient("pâtes", IngredientCategory.CEREAL, Dimension.MASS, null, null);
    private final Ingredient parmesan = ingredient("parmesan", IngredientCategory.DAIRY, Dimension.MASS, null, 0.4);
    private final Ingredient salt = staple("sel");

    private final Recipe pastaA = recipe("pâtes A").servings(4)
            .with(onion, 1, Unit.PIECE).with(pasta, 400, Unit.G).with(salt, 1, Unit.PINCH)
            .optional(parmesan, 40, Unit.G).build();
    private final Recipe pastaB = recipe("pâtes B").servings(2)
            .with(onion, 110, Unit.G).with(pasta, 250, Unit.G).build();

    @Test
    void needsAreSummedAndScaledToTheHousehold() {
        // A for 2 people (half of the recipe), B for 2 people (as written)
        Map<Ingredient, Double> needs = ShoppingCalculator.needs(List.of(new Meal(pastaA, 2), new Meal(pastaB, 2)));

        assertThat(needs).containsOnly(entry(onion, 1.5), entry(pasta, 450.0));  // 0.5 + 1 onion, 200 + 250 g
    }

    @Test
    void saltAndOptionalIngredientsAreNotBought() {
        Map<Ingredient, Double> needs = ShoppingCalculator.needs(List.of(new Meal(pastaA, 4)));

        assertThat(needs).doesNotContainKeys(salt, parmesan);
    }

    @Test
    void thePantryIsDeductedAndAmountsRoundedUp() {
        Map<Long, Double> pantry = Map.of(pasta.getId(), 180.0, onion.getId(), 2.0);

        Map<Ingredient, Double> missing = ShoppingCalculator.missing(
                List.of(new Meal(pastaA, 4), new Meal(pastaB, 4)), pantry);

        // pasta: 400 + 500 - 180 = 720 g; onions: 1 + 2 - 2 = 1
        assertThat(missing).containsOnly(entry(pasta, 720.0), entry(onion, 1.0));
    }

    @Test
    void piecesAreWholeAndGramsGoToTheNextTen() {
        assertThat(ShoppingCalculator.roundUp(1.2, Dimension.COUNT)).isEqualTo(2);
        assertThat(ShoppingCalculator.roundUp(2.0, Dimension.COUNT)).isEqualTo(2);
        assertThat(ShoppingCalculator.roundUp(123, Dimension.MASS)).isEqualTo(130);
        assertThat(ShoppingCalculator.roundUp(12, Dimension.VOLUME)).isEqualTo(15);
    }
}
