package io.github.alexisrodenas.mijote.ingredient;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Limit;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ingredients")
public class IngredientController {

    private final IngredientRepository ingredients;

    public IngredientController(IngredientRepository ingredients) {
        this.ingredients = ingredients;
    }

    /** Search by name (autocomplete), or the whole list without a query. */
    @GetMapping
    public List<IngredientDto> search(@RequestParam(required = false) String q,
                                      @RequestParam(defaultValue = "20") int limit) {
        List<Ingredient> found = (q == null || q.isBlank())
                ? ingredients.findAllByOrderByNameAsc()
                : ingredients.findByNameContainingIgnoreCaseOrderByNameAsc(q.trim(), Limit.of(Math.min(limit, 100)));
        return found.stream().map(IngredientDto::of).toList();
    }

    public record IngredientDto(Long id, String name, Aisle aisle, IngredientCategory category,
                                Unit baseUnit, List<Unit> units, boolean staple, Set<Allergen> allergens) {

        public static IngredientDto of(Ingredient i) {
            List<Unit> units = Arrays.stream(Unit.values()).filter(u -> Quantities.canConvert(i, u)).toList();
            return new IngredientDto(i.getId(), i.getName(), i.getAisle(), i.getCategory(), i.baseUnit(), units,
                    i.isStaple(), i.getAllergens());
        }
    }
}
