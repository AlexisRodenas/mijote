package io.github.alexisrodenas.mijote.pantry;

import io.github.alexisrodenas.mijote.common.ApiExceptions.NotFoundException;
import io.github.alexisrodenas.mijote.ingredient.Ingredient;
import io.github.alexisrodenas.mijote.ingredient.IngredientRepository;
import io.github.alexisrodenas.mijote.ingredient.Unit;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PantryService {

    private final PantryRepository pantry;
    private final IngredientRepository ingredients;

    public PantryService(PantryRepository pantry, IngredientRepository ingredients) {
        this.pantry = pantry;
        this.ingredients = ingredients;
    }

    @Transactional(readOnly = true)
    public List<PantryItem> list(long userId) {
        return pantry.findByUserIdOrderByIngredientNameAsc(userId);
    }

    /** Adds to the line of this ingredient, or creates it with the given unit. */
    public PantryItem add(long userId, Long ingredientId, BigDecimal quantity, Unit unit, LocalDate expiresOn) {
        Ingredient ingredient = ingredients.findById(ingredientId)
                .orElseThrow(() -> new NotFoundException("Ingredient", ingredientId));
        PantryItem item = pantry.findByUserIdAndIngredientId(userId, ingredientId)
                .orElseGet(() -> new PantryItem(userId, ingredient, unit));
        item.add(quantity.doubleValue(), unit, expiresOn);
        return pantry.save(item);
    }

    /** Takes a quantity out of the pantry (shopping item unticked, meal cooked). */
    public void remove(long userId, Long ingredientId, BigDecimal quantity, Unit unit) {
        pantry.findByUserIdAndIngredientId(userId, ingredientId)
                .ifPresent(item -> item.remove(quantity.doubleValue(), unit));
    }

    public PantryItem set(long userId, Long itemId, BigDecimal quantity, Unit unit, LocalDate expiresOn) {
        PantryItem item = owned(userId, itemId);
        item.set(quantity, unit, expiresOn);
        return item;
    }

    public void delete(long userId, Long itemId) {
        pantry.delete(owned(userId, itemId));
    }

    private PantryItem owned(long userId, Long itemId) {
        return pantry.findById(itemId)
                .filter(item -> item.getUserId().equals(userId))
                .orElseThrow(() -> new NotFoundException("Pantry item", itemId));
    }
}
