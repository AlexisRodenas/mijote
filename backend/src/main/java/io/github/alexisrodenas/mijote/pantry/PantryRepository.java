package io.github.alexisrodenas.mijote.pantry;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PantryRepository extends JpaRepository<PantryItem, Long> {

    List<PantryItem> findByUserIdOrderByIngredientNameAsc(Long userId);

    Optional<PantryItem> findByUserIdAndIngredientId(Long userId, Long ingredientId);
}
