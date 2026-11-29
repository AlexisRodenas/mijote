package io.github.alexisrodenas.mijote.planner;

import io.github.alexisrodenas.mijote.planner.PlanDtos.CheckRequest;
import io.github.alexisrodenas.mijote.planner.PlanDtos.GenerateRequest;
import io.github.alexisrodenas.mijote.planner.PlanDtos.Plan;
import io.github.alexisrodenas.mijote.planner.PlanDtos.SwapRequest;
import io.github.alexisrodenas.mijote.user.TokenService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/plans")
public class PlannerController {

    private final PlannerService service;

    public PlannerController(PlannerService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Plan generate(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody GenerateRequest request) {
        return service.generate(TokenService.userId(jwt), request);
    }

    @GetMapping("/current")
    public Plan current(@AuthenticationPrincipal Jwt jwt) {
        return service.current(TokenService.userId(jwt));
    }

    @GetMapping("/{weekStart}")
    public Plan get(@AuthenticationPrincipal Jwt jwt,
                    @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart) {
        return service.get(TokenService.userId(jwt), weekStart);
    }

    @PutMapping("/{planId}/meals/{mealId}")
    public Plan swap(@AuthenticationPrincipal Jwt jwt, @PathVariable Long planId, @PathVariable Long mealId,
                     @Valid @RequestBody SwapRequest request) {
        return service.swap(TokenService.userId(jwt), planId, mealId, request.recipeId());
    }

    @PutMapping("/{planId}/shopping/{itemId}")
    public Plan check(@AuthenticationPrincipal Jwt jwt, @PathVariable Long planId, @PathVariable Long itemId,
                      @RequestBody CheckRequest request) {
        return service.check(TokenService.userId(jwt), planId, itemId, request.checked());
    }
}
