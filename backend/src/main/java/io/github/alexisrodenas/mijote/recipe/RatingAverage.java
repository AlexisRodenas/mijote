package io.github.alexisrodenas.mijote.recipe;

/** Average mark of a recipe and the number of marks. */
public record RatingAverage(Long recipeId, Double average, Long count) {
}
