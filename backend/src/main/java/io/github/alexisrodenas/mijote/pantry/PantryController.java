package io.github.alexisrodenas.mijote.pantry;

import io.github.alexisrodenas.mijote.ingredient.Aisle;
import io.github.alexisrodenas.mijote.ingredient.Unit;
import io.github.alexisrodenas.mijote.user.TokenService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pantry")
public class PantryController {

    private final PantryService service;

    public PantryController(PantryService service) {
        this.service = service;
    }

    @GetMapping
    public List<ItemDto> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(TokenService.userId(jwt)).stream().map(ItemDto::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ItemDto add(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AddRequest request) {
        return ItemDto.of(service.add(TokenService.userId(jwt), request.ingredientId(), request.quantity(),
                request.unit(), request.expiresOn()));
    }

    /** Adds several lines at once (a photographed list, a whole shopping trip). */
    @PostMapping("/batch")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public List<ItemDto> addAll(@AuthenticationPrincipal Jwt jwt,
                                @Valid @RequestBody @NotEmpty @Size(max = 100) List<@Valid AddRequest> requests) {
        long userId = TokenService.userId(jwt);
        return requests.stream()
                .map(r -> ItemDto.of(service.add(userId, r.ingredientId(), r.quantity(), r.unit(), r.expiresOn())))
                .toList();
    }

    @PutMapping("/{id}")
    public ItemDto set(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @Valid @RequestBody SetRequest request) {
        return ItemDto.of(service.set(TokenService.userId(jwt), id, request.quantity(), request.unit(),
                request.expiresOn()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.delete(TokenService.userId(jwt), id);
    }

    public record AddRequest(@NotNull Long ingredientId,
                             @NotNull @Positive @DecimalMax("100000") BigDecimal quantity,
                             @NotNull Unit unit,
                             LocalDate expiresOn) {
    }

    public record SetRequest(@NotNull @PositiveOrZero @DecimalMax("100000") BigDecimal quantity,
                             @NotNull Unit unit,
                             LocalDate expiresOn) {
    }

    public record ItemDto(Long id, Long ingredientId, String name, Aisle aisle, BigDecimal quantity, Unit unit,
                          LocalDate expiresOn) {
        static ItemDto of(PantryItem item) {
            return new ItemDto(item.getId(), item.getIngredient().getId(), item.getIngredient().getName(),
                    item.getIngredient().getAisle(), item.getQuantity(), item.getUnit(), item.getExpiresOn());
        }
    }
}
