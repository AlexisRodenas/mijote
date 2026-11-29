package io.github.alexisrodenas.mijote.ingredient;

import static io.github.alexisrodenas.mijote.TestData.ingredient;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class QuantitiesTest {

    private final Ingredient onion = ingredient("oignon", IngredientCategory.VEGETABLE, Dimension.COUNT, 110.0, null);
    private final Ingredient oil = ingredient("huile", IngredientCategory.CONDIMENT, Dimension.VOLUME, null, 0.92);
    private final Ingredient flour = ingredient("farine", IngredientCategory.CEREAL, Dimension.MASS, null, 0.55);
    private final Ingredient beef = ingredient("bœuf", IngredientCategory.MEAT, Dimension.MASS, null, null);

    @Test
    void sameDimensionUsesTheUnitFactor() {
        assertThat(Quantities.toBase(flour, 1.5, Unit.KG)).isCloseTo(1500, within(0.001));
        assertThat(Quantities.toBase(oil, 2, Unit.TBSP)).isCloseTo(30, within(0.001));
        assertThat(Quantities.toBase(oil, 25, Unit.CL)).isCloseTo(250, within(0.001));
    }

    @Test
    void gramsBecomePiecesWithTheWeightPerPiece() {
        assertThat(Quantities.toBase(onion, 220, Unit.G)).isCloseTo(2, within(0.001));
        assertThat(Quantities.fromBase(onion, 3, Unit.G)).isCloseTo(330, within(0.001));
    }

    @Test
    void spoonsBecomeGramsWithTheDensity() {
        // 2 tablespoons = 30 ml of flour, at 0.55 g/ml
        assertThat(Quantities.toBase(flour, 2, Unit.TBSP)).isCloseTo(16.5, within(0.001));
    }

    @Test
    void impossibleConversionsAreRefused() {
        assertThat(Quantities.canConvert(beef, Unit.PIECE)).isFalse();
        assertThat(Quantities.canConvert(beef, Unit.KG)).isTrue();
        assertThatThrownBy(() -> Quantities.toBase(beef, 1, Unit.TBSP))
                .isInstanceOf(IncompatibleUnitException.class)
                .hasMessageContaining("bœuf");
    }
}
