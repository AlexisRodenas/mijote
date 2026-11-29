package io.github.alexisrodenas.mijote.recipe;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;

/** A member's mark (1 to 5) and comment on a recipe; one per member and recipe. */
@Entity
@Table(name = "recipe_rating")
@IdClass(Rating.Key.class)
public class Rating {

    public record Key(Long recipeId, Long userId) implements Serializable {
    }

    @Id
    @Column(name = "recipe_id")
    private Long recipeId;

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false)
    private short stars;

    @Column(length = 1000)
    private String comment;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Rating() {
    }

    public Rating(Long recipeId, Long userId) {
        this.recipeId = recipeId;
        this.userId = userId;
    }

    public void update(int stars, String comment) {
        this.stars = (short) stars;
        this.comment = comment;
        this.createdAt = Instant.now();
    }

    public int getStars() {
        return stars;
    }

    public String getComment() {
        return comment;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
