package io.github.alexisrodenas.mijote.pantry;

import io.github.alexisrodenas.mijote.ingredient.Ingredient;
import io.github.alexisrodenas.mijote.ingredient.Quantities;
import io.github.alexisrodenas.mijote.ingredient.Unit;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;

/** What a user has at home of one ingredient (one line per ingredient). */
@Entity
@Table(name = "pantry_item")
public class PantryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "ingredient_id")
    private Ingredient ingredient;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Unit unit;

    @Column(name = "expires_on")
    private LocalDate expiresOn;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected PantryItem() {
    }

    public PantryItem(Long userId, Ingredient ingredient, Unit unit) {
        if (!Quantities.canConvert(ingredient, unit)) {
            throw new IllegalArgumentException("Unit %s cannot be used for %s".formatted(unit, ingredient.getName()));
        }
        this.userId = userId;
        this.ingredient = ingredient;
        this.unit = unit;
        this.quantity = BigDecimal.ZERO;
    }

    /** Adds a quantity given in any compatible unit; keeps the earliest expiry date. */
    public void add(double amount, Unit amountUnit, LocalDate expiry) {
        double base = Quantities.toBase(ingredient, amount, amountUnit);
        double inOwnUnit = Quantities.fromBase(ingredient, base, unit);
        setQuantity(quantity.doubleValue() + inOwnUnit);
        if (expiry != null && (expiresOn == null || expiry.isBefore(expiresOn))) {
            expiresOn = expiry;
        }
    }

    /** Removes up to the given amount; the quantity never goes below zero. */
    public void remove(double amount, Unit amountUnit) {
        double base = Quantities.toBase(ingredient, amount, amountUnit);
        setQuantity(Math.max(0, quantity.doubleValue() - Quantities.fromBase(ingredient, base, unit)));
    }

    public void set(BigDecimal newQuantity, Unit newUnit, LocalDate expiry) {
        if (!Quantities.canConvert(ingredient, newUnit)) {
            throw new IllegalArgumentException("Unit %s cannot be used for %s".formatted(newUnit, ingredient.getName()));
        }
        this.unit = newUnit;
        setQuantity(newQuantity.doubleValue());
        this.expiresOn = expiry;
    }

    /** Quantity in the ingredient's base unit (g, ml or pieces). */
    public double baseQuantity() {
        return Quantities.toBase(ingredient, quantity.doubleValue(), unit);
    }

    private void setQuantity(double value) {
        this.quantity = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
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

    public LocalDate getExpiresOn() {
        return expiresOn;
    }
}
