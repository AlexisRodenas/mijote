package io.github.alexisrodenas.mijote.user;

import io.github.alexisrodenas.mijote.common.ApiExceptions.NotFoundException;
import io.github.alexisrodenas.mijote.ingredient.Allergen;
import io.github.alexisrodenas.mijote.ingredient.Diet;
import io.github.alexisrodenas.mijote.ingredient.Ingredient;
import io.github.alexisrodenas.mijote.ingredient.IngredientRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Set;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me/preferences")
public class PreferencesController {

    private final PreferencesRepository preferences;
    private final IngredientRepository ingredients;

    public PreferencesController(PreferencesRepository preferences, IngredientRepository ingredients) {
        this.preferences = preferences;
        this.ingredients = ingredients;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public PreferencesDto get(@AuthenticationPrincipal Jwt jwt) {
        return PreferencesDto.of(load(TokenService.userId(jwt)));
    }

    @PutMapping
    @Transactional
    public PreferencesDto update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PreferencesDto request) {
        Preferences prefs = load(TokenService.userId(jwt));
        prefs.setHouseholdSize(request.householdSize());
        prefs.setDiet(request.diet());
        prefs.setMaxTotalMinutes(request.maxTotalMinutes());
        prefs.setPreferStock(request.preferStock());
        prefs.setMealsPerWeek(request.mealsPerWeek());
        List<Ingredient> excluded = ingredients.findAllById(request.excludedIngredientIds());
        if (excluded.size() != request.excludedIngredientIds().size()) {
            throw new IllegalArgumentException("Unknown ingredient in excludedIngredientIds");
        }
        prefs.getExcludedIngredients().clear();
        prefs.getExcludedIngredients().addAll(excluded);
        prefs.getAllergens().clear();
        prefs.getAllergens().addAll(request.allergens());
        return PreferencesDto.of(prefs);
    }

    private Preferences load(long userId) {
        return preferences.findById(userId).orElseThrow(() -> new NotFoundException("Preferences of user", userId));
    }

    public record PreferencesDto(@Min(1) @Max(12) int householdSize,
                                 @NotNull Diet diet,
                                 @Min(5) Integer maxTotalMinutes,
                                 boolean preferStock,
                                 @Min(1) @Max(14) int mealsPerWeek,
                                 @NotNull Set<Long> excludedIngredientIds,
                                 @NotNull Set<Allergen> allergens) {

        static PreferencesDto of(Preferences p) {
            return new PreferencesDto(p.getHouseholdSize(), p.getDiet(), p.getMaxTotalMinutes(), p.isPreferStock(),
                    p.getMealsPerWeek(),
                    Set.copyOf(p.getExcludedIngredients().stream().map(Ingredient::getId).toList()),
                    Set.copyOf(p.getAllergens()));
        }
    }
}
