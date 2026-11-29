package io.github.alexisrodenas.mijote.recipe;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RecipeRepository extends JpaRepository<Recipe, Long>, JpaSpecificationExecutor<Recipe> {

    /** Recipes a user may plan: public ones and their own private ones, with their ingredients. */
    default List<Recipe> findPlannableBy(Long userId) {
        return findVisibleTo(Recipe.Visibility.PUBLIC, userId);
    }

    @EntityGraph(attributePaths = {"ingredients", "ingredients.ingredient"})
    @Query("select distinct r from Recipe r where r.visibility = :publicVisibility or r.author.id = :userId")
    List<Recipe> findVisibleTo(@Param("publicVisibility") Recipe.Visibility publicVisibility,
                               @Param("userId") Long userId);

    boolean existsByTitleIgnoreCaseAndAuthorIsNull(String title);

    @Query("select count(m) > 0 from PlannedMeal m where m.recipe.id = :recipeId")
    boolean isUsedInAPlan(@Param("recipeId") Long recipeId);
}
