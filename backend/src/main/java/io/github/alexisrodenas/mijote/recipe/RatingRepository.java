package io.github.alexisrodenas.mijote.recipe;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RatingRepository extends JpaRepository<Rating, Rating.Key> {

    @Query("""
            select new io.github.alexisrodenas.mijote.recipe.RatingAverage(r.recipeId, avg(r.stars), count(r))
            from Rating r where r.recipeId in :recipeIds group by r.recipeId""")
    List<RatingAverage> averages(@Param("recipeIds") Collection<Long> recipeIds);

    @Query("""
            select new io.github.alexisrodenas.mijote.recipe.RatingView(r.stars, r.comment, r.createdAt, u.displayName)
            from Rating r join User u on u.id = r.userId
            where r.recipeId = :recipeId order by r.createdAt desc""")
    List<RatingView> forRecipe(@Param("recipeId") Long recipeId);
}
