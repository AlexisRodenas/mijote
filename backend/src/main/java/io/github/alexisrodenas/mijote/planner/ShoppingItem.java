package io.github.alexisrodenas.mijote.planner;

import io.github.alexisrodenas.mijote.ingredient.Ingredient;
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
import java.math.RoundingMode;

/** One line of the shopping list, in the ingredient's base unit. Ticked = bought and in the pantry. */
@Entity
@Table(name = "shopping_item")
public class ShoppingItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id")
    private MealPlan plan;

    @ManyToOne(optional = false)
    @JoinColumn(name = "ingredient_id")
    private Ingredient ingredient;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Unit unit;

    @Column(nullable = false)
    private boolean checked;

    protected ShoppingItem() {
    }

    public ShoppingItem(Ingredient ingredient, double baseQuantity) {
        this.ingredient = ingredient;
        this.unit = ingredient.baseUnit();
        setQuantity(baseQuantity);
    }

    void attach(MealPlan plan) {
        this.plan = plan;
    }

    public void setQuantity(double baseQuantity) {
        this.quantity = BigDecimal.valueOf(baseQuantity).setScale(2, RoundingMode.HALF_UP);
    }

    public Long getId() {
        return id;
    }

    public MealPlan getPlan() {
        return plan;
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

    public boolean isChecked() {
        return checked;
    }

    public void setChecked(boolean checked) {
        this.checked = checked;
    }
}
