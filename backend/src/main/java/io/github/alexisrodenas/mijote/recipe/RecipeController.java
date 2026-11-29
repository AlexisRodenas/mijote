package io.github.alexisrodenas.mijote.recipe;

import io.github.alexisrodenas.mijote.ingredient.Diet;
import io.github.alexisrodenas.mijote.recipe.RecipeDtos.Detail;
import io.github.alexisrodenas.mijote.recipe.RecipeDtos.Page;
import io.github.alexisrodenas.mijote.recipe.RecipeDtos.RatingRequest;
import io.github.alexisrodenas.mijote.recipe.RecipeDtos.Request;
import io.github.alexisrodenas.mijote.recipe.RecipeDtos.Summary;
import io.github.alexisrodenas.mijote.user.TokenService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/recipes")
public class RecipeController {

    private final RecipeService service;

    public RecipeController(RecipeService service) {
        this.service = service;
    }

    @GetMapping
    public Page<Summary> search(@AuthenticationPrincipal Jwt jwt,
                                @RequestParam(required = false) String q,
                                @RequestParam(required = false) String tag,
                                @RequestParam(required = false) Integer maxMinutes,
                                @RequestParam(required = false) Diet diet,
                                @RequestParam(defaultValue = "false") boolean mine,
                                @RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "20") int size) {
        return service.search(new RecipeSearch(q, tag, maxMinutes, diet, mine), userIdOrNull(jwt), page, size);
    }

    @GetMapping("/{id}")
    public Detail get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.get(id, userIdOrNull(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Detail create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Request request) {
        return service.create(request, TokenService.userId(jwt));
    }

    @PutMapping("/{id}")
    public Detail update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @Valid @RequestBody Request request) {
        return service.update(id, request, TokenService.userId(jwt));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.delete(id, TokenService.userId(jwt));
    }

    @PutMapping("/{id}/rating")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rate(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @Valid @RequestBody RatingRequest request) {
        service.rate(id, TokenService.userId(jwt), request);
    }

    @GetMapping("/{id}/ratings")
    public List<RatingView> ratings(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.ratings(id, userIdOrNull(jwt));
    }

    private static Long userIdOrNull(Jwt jwt) {
        return jwt == null ? null : TokenService.userId(jwt);
    }
}
