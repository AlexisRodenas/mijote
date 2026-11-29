package io.github.alexisrodenas.mijote.ingredient;

import java.util.EnumSet;
import java.util.Set;

/** Eating habits, defined by the ingredient categories they refuse. */
public enum Diet {
    OMNIVORE(EnumSet.noneOf(IngredientCategory.class)),
    PESCATARIAN(EnumSet.of(IngredientCategory.MEAT)),
    VEGETARIAN(EnumSet.of(IngredientCategory.MEAT, IngredientCategory.FISH, IngredientCategory.SEAFOOD)),
    VEGAN(EnumSet.of(IngredientCategory.MEAT, IngredientCategory.FISH, IngredientCategory.SEAFOOD,
            IngredientCategory.DAIRY, IngredientCategory.EGG, IngredientCategory.HONEY));

    private final Set<IngredientCategory> refused;

    Diet(Set<IngredientCategory> refused) {
        this.refused = refused;
    }

    public boolean allows(IngredientCategory category) {
        return !refused.contains(category);
    }

    public Set<IngredientCategory> refused() {
        return Set.copyOf(refused);
    }
}
