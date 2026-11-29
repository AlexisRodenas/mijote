package io.github.alexisrodenas.mijote.recipe;

import io.github.alexisrodenas.mijote.ingredient.Diet;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.data.jpa.domain.Specification;

/** Search criteria for the recipe list, turned into a single SQL query. */
public record RecipeSearch(String text, String tag, Integer maxMinutes, Diet diet, boolean mineOnly) {

    /** Recipes matching every criterion, among those the user may see. */
    public Specification<Recipe> toSpecification(Long userId) {
        return (root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();

            var author = root.join("author", JoinType.LEFT);
            Predicate isPublic = cb.equal(root.get("visibility"), Recipe.Visibility.PUBLIC);
            where.add(userId == null ? isPublic : cb.or(isPublic, cb.equal(author.get("id"), userId)));
            if (mineOnly) {
                where.add(userId == null ? cb.disjunction() : cb.equal(author.get("id"), userId));
            }
            if (text != null && !text.isBlank()) {
                where.add(cb.like(cb.lower(root.get("title")), "%" + text.trim().toLowerCase() + "%"));
            }
            if (tag != null && !tag.isBlank()) {
                where.add(cb.isMember(tag.trim().toLowerCase(), root.<Set<String>>get("tags")));
            }
            if (maxMinutes != null) {
                where.add(cb.le(cb.sum(root.<Integer>get("prepMinutes"), root.<Integer>get("cookMinutes")), maxMinutes));
            }
            if (diet != null && diet != Diet.OMNIVORE) {
                // no required ingredient from a category the diet refuses
                Subquery<Long> refused = query.subquery(Long.class);
                var line = refused.from(RecipeIngredient.class);
                refused.select(line.get("id")).where(
                        cb.equal(line.get("recipe"), root),
                        cb.isFalse(line.get("optional")),
                        line.get("ingredient").get("category").in(diet.refused()));
                where.add(cb.not(cb.exists(refused)));
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
    }
}
