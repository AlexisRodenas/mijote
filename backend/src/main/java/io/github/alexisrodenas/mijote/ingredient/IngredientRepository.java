package io.github.alexisrodenas.mijote.ingredient;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IngredientRepository extends JpaRepository<Ingredient, Long> {

    Optional<Ingredient> findByNameIgnoreCase(String name);

    List<Ingredient> findByNameContainingIgnoreCaseOrderByNameAsc(String text, Limit limit);

    List<Ingredient> findAllByOrderByNameAsc();
}
