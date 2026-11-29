package io.github.alexisrodenas.mijote.planner;

import io.github.alexisrodenas.mijote.recipe.Recipe;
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
import java.time.LocalDate;

@Entity
@Table(name = "planned_meal")
public class PlannedMeal {

    public enum Slot { LUNCH, DINNER }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id")
    private MealPlan plan;

    @Column(nullable = false)
    private LocalDate day;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Slot slot;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recipe_id")
    private Recipe recipe;

    @Column(nullable = false)
    private int servings;

    protected PlannedMeal() {
    }

    public PlannedMeal(LocalDate day, Slot slot, Recipe recipe, int servings) {
        this.day = day;
        this.slot = slot;
        this.recipe = recipe;
        this.servings = servings;
    }

    void attach(MealPlan plan) {
        this.plan = plan;
    }

    public Long getId() {
        return id;
    }

    public LocalDate getDay() {
        return day;
    }

    public Slot getSlot() {
        return slot;
    }

    public Recipe getRecipe() {
        return recipe;
    }

    public void setRecipe(Recipe recipe) {
        this.recipe = recipe;
    }

    public int getServings() {
        return servings;
    }
}
