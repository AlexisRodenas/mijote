package io.github.alexisrodenas.mijote.ingredient;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "ingredient")
public class Ingredient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Aisle aisle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private IngredientCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Dimension dimension;

    @Column(name = "grams_per_piece", precision = 10, scale = 2)
    private BigDecimal gramsPerPiece;

    @Column(name = "grams_per_ml", precision = 10, scale = 3)
    private BigDecimal gramsPerMl;

    @Column(nullable = false)
    private boolean staple;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "ingredient_allergen", joinColumns = @JoinColumn(name = "ingredient_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "allergen")
    private Set<Allergen> allergens = new HashSet<>();

    protected Ingredient() {
    }

    public Ingredient(String name, Aisle aisle, IngredientCategory category, Dimension dimension,
                      Double gramsPerPiece, Double gramsPerMl, boolean staple, Set<Allergen> allergens) {
        this.name = name;
        this.aisle = aisle;
        this.category = category;
        this.dimension = dimension;
        this.gramsPerPiece = gramsPerPiece == null ? null : BigDecimal.valueOf(gramsPerPiece);
        this.gramsPerMl = gramsPerMl == null ? null : BigDecimal.valueOf(gramsPerMl);
        this.staple = staple;
        this.allergens = new HashSet<>(allergens);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Aisle getAisle() {
        return aisle;
    }

    public IngredientCategory getCategory() {
        return category;
    }

    public Dimension getDimension() {
        return dimension;
    }

    public Double getGramsPerPiece() {
        return gramsPerPiece == null ? null : gramsPerPiece.doubleValue();
    }

    public Double getGramsPerMl() {
        return gramsPerMl == null ? null : gramsPerMl.doubleValue();
    }

    public boolean isStaple() {
        return staple;
    }

    public Set<Allergen> getAllergens() {
        return allergens;
    }

    /** Base unit used to compare and add quantities of this ingredient. */
    public Unit baseUnit() {
        return Unit.baseOf(dimension);
    }
}
