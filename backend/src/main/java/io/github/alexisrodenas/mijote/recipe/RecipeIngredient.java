package io.github.alexisrodenas.mijote.recipe;

import io.github.alexisrodenas.mijote.ingredient.Ingredient;
import io.github.alexisrodenas.mijote.ingredient.Quantities;
import io.github.alexisrodenas.mijote.ingredient.Unit;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** One line of a recipe: an ingredient, a quantity and a unit. */
@Entity
@Table(name = "recipe_ingredient")
public class RecipeIngredient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipe_id")
    private Recipe recipe;

    @ManyToOne(optional = false)
    @JoinColumn(name = "ingredient_id")
    private Ingredient ingredient;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Unit unit;

    @Column(nullable = false)
    private boolean optional;

    @Column(nullable = false)
    private int position;

    protected RecipeIngredient() {
    }

    public RecipeIngredient(Ingredient ingredient, BigDecimal quantity, Unit unit, boolean optional) {
        if (!Quantities.canConvert(ingredient, unit)) {
            throw new IllegalArgumentException("Unit %s cannot be used for %s".formatted(unit, ingredient.getName()));
        }
        this.ingredient = ingredient;
        this.quantity = quantity;
        this.unit = unit;
        this.optional = optional;
    }

    void attach(Recipe recipe, int position) {
        this.recipe = recipe;
        this.position = position;
    }

    /** Quantity in the ingredient's base unit, for the given number of servings. */
    public double baseQuantityFor(int recipeServings, int wantedServings) {
        double scale = (double) wantedServings / recipeServings;
        return Quantities.toBase(ingredient, quantity.doubleValue(), unit) * scale;
    }

    public Ingredient getIngredient() {
        return ingredient;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public Unit getUnit() {
        return unit;
    }

    public boolean isOptional() {
        return optional;
    }
}
