package io.github.alexisrodenas.mijote.recipe;

import java.time.Instant;

/** A mark and comment as shown under a recipe. */
public record RatingView(int stars, String comment, Instant createdAt, String author) {
}
