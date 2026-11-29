package io.github.alexisrodenas.mijote.recipe;

import io.github.alexisrodenas.mijote.common.ApiExceptions.ConflictException;
import io.github.alexisrodenas.mijote.common.ApiExceptions.ForbiddenException;
import io.github.alexisrodenas.mijote.common.ApiExceptions.NotFoundException;
import io.github.alexisrodenas.mijote.ingredient.Diet;
import io.github.alexisrodenas.mijote.ingredient.Ingredient;
import io.github.alexisrodenas.mijote.ingredient.IngredientRepository;
import io.github.alexisrodenas.mijote.recipe.RecipeDtos.Detail;
import io.github.alexisrodenas.mijote.recipe.RecipeDtos.Line;
import io.github.alexisrodenas.mijote.recipe.RecipeDtos.Page;
import io.github.alexisrodenas.mijote.recipe.RecipeDtos.RatingRequest;
import io.github.alexisrodenas.mijote.recipe.RecipeDtos.Request;
import io.github.alexisrodenas.mijote.recipe.RecipeDtos.Summary;
import io.github.alexisrodenas.mijote.user.User;
import io.github.alexisrodenas.mijote.user.UserRepository;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RecipeService {

    static final String TEAM_AUTHOR = "Mijote";

    private final RecipeRepository recipes;
    private final RatingRepository ratings;
    private final IngredientRepository ingredients;
    private final UserRepository users;

    public RecipeService(RecipeRepository recipes, RatingRepository ratings,
                         IngredientRepository ingredients, UserRepository users) {
        this.recipes = recipes;
        this.ratings = ratings;
        this.ingredients = ingredients;
        this.users = users;
    }

    public Page<Summary> search(RecipeSearch search, Long userId, int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 50), Sort.by("title"));
        var found = recipes.findAll(search.toSpecification(userId), pageable);
        Map<Long, RatingAverage> averages = averagesOf(found.getContent());
        List<Summary> items = found.getContent().stream()
                .map(r -> summary(r, averages.get(r.getId()), userId))
                .toList();
        return new Page<>(items, found.getNumber(), found.getSize(), found.getTotalElements(), found.getTotalPages());
    }

    public Detail get(Long id, Long userId) {
        Recipe recipe = visible(id, userId);
        RatingAverage average = averagesOf(List.of(recipe)).get(id);
        List<Line> lines = recipe.getIngredients().stream()
                .map(l -> new Line(l.getIngredient().getId(), l.getIngredient().getName(), l.getQuantity(),
                        l.getUnit(), l.isOptional(), l.getIngredient().getAisle()))
                .toList();
        List<Diet> diets = Arrays.stream(Diet.values()).filter(recipe::fits).toList();
        return new Detail(recipe.getId(), recipe.getTitle(), recipe.getDescription(), recipe.getServings(),
                recipe.getPrepMinutes(), recipe.getCookMinutes(), recipe.getDifficulty(), recipe.getCost(),
                recipe.getVisibility(), Set.copyOf(recipe.getTags()), authorName(recipe),
                recipe.isAuthoredBy(userId), average == null ? null : average.average(),
                average == null ? 0 : average.count(), lines, List.copyOf(recipe.getSteps()), recipe.allergens(), diets);
    }

    @Transactional
    public Detail create(Request request, long userId) {
        User author = users.getReferenceById(userId);
        Recipe recipe = new Recipe(author, request.title().trim());
        apply(recipe, request);
        return get(recipes.save(recipe).getId(), userId);
    }

    @Transactional
    public Detail update(Long id, Request request, long userId) {
        Recipe recipe = owned(id, userId);
        apply(recipe, request);
        recipe.touch();
        return get(id, userId);
    }

    @Transactional
    public void delete(Long id, long userId) {
        Recipe recipe = owned(id, userId);
        if (recipes.isUsedInAPlan(id)) {
            throw new ConflictException("This recipe is used in a meal plan: make it private instead");
        }
        recipes.delete(recipe);
    }

    @Transactional
    public void rate(Long id, long userId, RatingRequest request) {
        Recipe recipe = visible(id, userId);
        if (recipe.isAuthoredBy(userId)) {
            throw new ForbiddenException("You cannot rate your own recipe");
        }
        Rating rating = ratings.findById(new Rating.Key(id, userId)).orElseGet(() -> new Rating(id, userId));
        rating.update(request.stars(), request.comment() == null ? null : request.comment().trim());
        ratings.save(rating);
    }

    public List<RatingView> ratings(Long id, Long userId) {
        visible(id, userId);
        return ratings.forRecipe(id);
    }

    private void apply(Recipe recipe, Request request) {
        recipe.setTitle(request.title().trim());
        recipe.setDescription(request.description());
        recipe.setServings(request.servings());
        recipe.setPrepMinutes(request.prepMinutes());
        recipe.setCookMinutes(request.cookMinutes());
        recipe.setDifficulty(request.difficulty());
        recipe.setCost(request.cost());
        recipe.setVisibility(request.visibility());

        Set<Long> ids = request.ingredients().stream().map(RecipeDtos.IngredientLine::ingredientId)
                .collect(Collectors.toSet());
        if (ids.size() != request.ingredients().size()) {
            throw new IllegalArgumentException("An ingredient appears twice in the recipe");
        }
        Map<Long, Ingredient> byId = ingredients.findAllById(ids).stream()
                .collect(Collectors.toMap(Ingredient::getId, Function.identity()));
        recipe.replaceIngredients(request.ingredients().stream().map(line -> {
            Ingredient ingredient = byId.get(line.ingredientId());
            if (ingredient == null) {
                throw new NotFoundException("Ingredient", line.ingredientId());
            }
            return new RecipeIngredient(ingredient, line.quantity(), line.unit(), line.optional());
        }).toList());

        recipe.getSteps().clear();
        request.steps().forEach(step -> recipe.getSteps().add(step.trim()));
        recipe.getTags().clear();
        if (request.tags() != null) {
            request.tags().forEach(tag -> recipe.getTags().add(tag.trim().toLowerCase()));
        }
    }

    private Recipe visible(Long id, Long userId) {
        Recipe recipe = recipes.findById(id).orElseThrow(() -> new NotFoundException("Recipe", id));
        if (recipe.getVisibility() == Recipe.Visibility.PRIVATE && !recipe.isAuthoredBy(userId)) {
            throw new NotFoundException("Recipe", id);  // do not reveal that a private recipe exists
        }
        return recipe;
    }

    private Recipe owned(Long id, long userId) {
        Recipe recipe = visible(id, userId);
        if (!recipe.isAuthoredBy(userId)) {
            throw new ForbiddenException("Only the author can change this recipe");
        }
        return recipe;
    }

    private Map<Long, RatingAverage> averagesOf(List<Recipe> list) {
        if (list.isEmpty()) {
            return Map.of();
        }
        return ratings.averages(list.stream().map(Recipe::getId).toList()).stream()
                .collect(Collectors.toMap(RatingAverage::recipeId, Function.identity()));
    }

    private static Summary summary(Recipe r, RatingAverage average, Long userId) {
        return new Summary(r.getId(), r.getTitle(), r.getDescription(), r.getServings(), r.totalMinutes(),
                r.getDifficulty(), r.getCost(), Set.copyOf(r.getTags()), authorName(r),
                average == null ? null : average.average(), average == null ? 0 : average.count(),
                r.getVisibility(), r.isAuthoredBy(userId));
    }

    private static String authorName(Recipe recipe) {
        return recipe.getAuthor() == null ? TEAM_AUTHOR : recipe.getAuthor().getDisplayName();
    }
}
