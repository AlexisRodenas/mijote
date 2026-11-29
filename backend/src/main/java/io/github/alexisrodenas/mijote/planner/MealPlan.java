package io.github.alexisrodenas.mijote.planner;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** The meals of one week for one user, and the shopping list that goes with them. */
@Entity
@Table(name = "meal_plan")
public class MealPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "week_start", nullable = false)
    private LocalDate weekStart;

    @Column(name = "prefer_stock", nullable = false)
    private boolean preferStock;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("day ASC, slot DESC")  // LUNCH before DINNER
    private List<PlannedMeal> meals = new ArrayList<>();

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ShoppingItem> shoppingItems = new ArrayList<>();

    protected MealPlan() {
    }

    public MealPlan(Long userId, LocalDate weekStart, boolean preferStock) {
        this.userId = userId;
        this.weekStart = weekStart;
        this.preferStock = preferStock;
    }

    public void addMeal(PlannedMeal meal) {
        meal.attach(this);
        meals.add(meal);
    }

    public void addShoppingItem(ShoppingItem item) {
        item.attach(this);
        shoppingItems.add(item);
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public LocalDate getWeekStart() {
        return weekStart;
    }

    public boolean isPreferStock() {
        return preferStock;
    }

    public List<PlannedMeal> getMeals() {
        return meals;
    }

    public List<ShoppingItem> getShoppingItems() {
        return shoppingItems;
    }
}
