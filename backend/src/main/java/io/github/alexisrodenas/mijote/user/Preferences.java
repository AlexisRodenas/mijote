package io.github.alexisrodenas.mijote.user;

import io.github.alexisrodenas.mijote.ingredient.Allergen;
import io.github.alexisrodenas.mijote.ingredient.Diet;
import io.github.alexisrodenas.mijote.ingredient.Ingredient;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.Set;

/** What the user eats and how they want their week planned. */
@Entity
@Table(name = "user_preferences")
public class Preferences {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "household_size", nullable = false)
    private int householdSize = 2;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Diet diet = Diet.OMNIVORE;

    @Column(name = "max_total_minutes")
    private Integer maxTotalMinutes;

    /** Pick recipes that use what is already in the pantry before buying anything. */
    @Column(name = "prefer_stock", nullable = false)
    private boolean preferStock = true;

    @Column(name = "meals_per_week", nullable = false)
    private int mealsPerWeek = 7;

    @ManyToMany
    @JoinTable(name = "user_excluded_ingredient",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "ingredient_id"))
    private Set<Ingredient> excludedIngredients = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "user_allergen", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "allergen")
    private Set<Allergen> allergens = new HashSet<>();

    protected Preferences() {
    }

    public Preferences(Long userId) {
        this.userId = userId;
    }

    public Long getUserId() {
        return userId;
    }

    public int getHouseholdSize() {
        return householdSize;
    }

    public void setHouseholdSize(int householdSize) {
        this.householdSize = householdSize;
    }

    public Diet getDiet() {
        return diet;
    }

    public void setDiet(Diet diet) {
        this.diet = diet;
    }

    public Integer getMaxTotalMinutes() {
        return maxTotalMinutes;
    }

    public void setMaxTotalMinutes(Integer maxTotalMinutes) {
        this.maxTotalMinutes = maxTotalMinutes;
    }

    public boolean isPreferStock() {
        return preferStock;
    }

    public void setPreferStock(boolean preferStock) {
        this.preferStock = preferStock;
    }

    public int getMealsPerWeek() {
        return mealsPerWeek;
    }

    public void setMealsPerWeek(int mealsPerWeek) {
        this.mealsPerWeek = mealsPerWeek;
    }

    public Set<Ingredient> getExcludedIngredients() {
        return excludedIngredients;
    }

    public Set<Allergen> getAllergens() {
        return allergens;
    }
}
