package io.github.alexisrodenas.mijote;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** The API end to end, against a real PostgreSQL database; every test is rolled back. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ApiFlowTest {

    @Autowired
    MockMvc mvc;

    @Test
    void publicReadsWorkWithoutAccountButTheRestNeedsAToken() throws Exception {
        mvc.perform(get("/api/recipes")).andExpect(status().isOk());
        mvc.perform(get("/api/ingredients").param("q", "oign")).andExpect(status().isOk());
        mvc.perform(get("/api/pantry")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/pantry").header("Authorization", "Bearer not-a-token")).andExpect(status().isUnauthorized());
    }

    @Test
    void registerThenLogin() throws Exception {
        String email = "alice-" + UUID.randomUUID() + "@example.com";
        mvc.perform(json(post("/api/auth/register"), """
                {"email": "%s", "password": "motdepasse123", "displayName": "Alice"}""".formatted(email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty());
        mvc.perform(json(post("/api/auth/register"), """
                {"email": "%s", "password": "motdepasse123", "displayName": "Alice"}""".formatted(email)))
                .andExpect(status().isConflict());
        mvc.perform(json(post("/api/auth/login"), """
                {"email": "%s", "password": "wrong-password"}""".formatted(email)))
                .andExpect(status().isUnauthorized());
        mvc.perform(json(post("/api/auth/login"), """
                {"email": "%s", "password": "motdepasse123"}""".formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.displayName").value("Alice"));
    }

    @Test
    void invalidInputIsRejected() throws Exception {
        String token = register("Bob");
        mvc.perform(json(post("/api/auth/register"), """
                {"email": "not-an-email", "password": "short", "displayName": ""}"""))
                .andExpect(status().isBadRequest());
        // minced beef cannot be counted in pieces
        mvc.perform(auth(json(post("/api/recipes"), recipeJson("Bœuf à la pièce", "PUBLIC",
                ingredientId("bœuf haché"), "PIECE")), token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyTheAuthorChangesARecipeAndPrivateRecipesStayHidden() throws Exception {
        String alice = register("Alice");
        String bob = register("Bob");
        long beef = ingredientId("bœuf haché");

        String created = mvc.perform(auth(json(post("/api/recipes"), recipeJson("Bœuf secret", "PRIVATE", beef, "G")), alice))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mine").value(true))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(created, "$.id");

        mvc.perform(auth(get("/api/recipes/" + id), bob)).andExpect(status().isNotFound());
        mvc.perform(get("/api/recipes/" + id)).andExpect(status().isNotFound());

        mvc.perform(auth(json(put("/api/recipes/" + id), recipeJson("Bœuf partagé", "PUBLIC", beef, "G")), alice))
                .andExpect(status().isOk());
        mvc.perform(auth(get("/api/recipes/" + id), bob))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Bœuf partagé"))
                .andExpect(jsonPath("$.author").value("Alice"));

        mvc.perform(auth(json(put("/api/recipes/" + id), recipeJson("Volé", "PUBLIC", beef, "G")), bob))
                .andExpect(status().isForbidden());
        mvc.perform(auth(json(put("/api/recipes/" + id + "/rating"), """
                {"stars": 5, "comment": "Délicieux"}"""), alice))
                .andExpect(status().isForbidden());
        mvc.perform(auth(json(put("/api/recipes/" + id + "/rating"), """
                {"stars": 4, "comment": "Délicieux"}"""), bob))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/recipes/" + id + "/ratings"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].author").value("Bob"));
        mvc.perform(get("/api/recipes/" + id))
                .andExpect(jsonPath("$.averageRating").value(4.0));
    }

    @Test
    void thePantryMergesTheSameIngredient() throws Exception {
        String token = register("Chloé");
        long potato = ingredientId("pomme de terre");

        mvc.perform(auth(json(post("/api/pantry"), pantryJson(potato, "500", "G")), token)).andExpect(status().isCreated());
        mvc.perform(auth(json(post("/api/pantry"), pantryJson(potato, "1", "KG")), token)).andExpect(status().isCreated());

        mvc.perform(auth(get("/api/pantry"), token))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].quantity").value(1500.0))
                .andExpect(jsonPath("$[0].unit").value("G"));
    }

    @Test
    void aVegetarianWeekWithItsShoppingList() throws Exception {
        String token = register("Dana");
        mvc.perform(auth(json(put("/api/me/preferences"), """
                {"householdSize": 2, "diet": "VEGETARIAN", "maxTotalMinutes": null, "preferStock": true,
                 "mealsPerWeek": 4, "excludedIngredientIds": [], "allergens": []}"""), token))
                .andExpect(status().isOk());
        mvc.perform(auth(json(post("/api/pantry"), pantryJson(ingredientId("courgette"), "3", "PIECE")), token));

        String plan = mvc.perform(auth(json(post("/api/plans"), """
                {"weekStart": "2026-12-07", "meals": 4, "seed": 3}"""), token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.weekStart").value("2026-12-07"))
                .andExpect(jsonPath("$.meals", hasSize(4)))
                .andReturn().getResponse().getContentAsString();

        List<Integer> recipeIds = JsonPath.read(plan, "$.meals[*].recipeId");
        for (Integer recipeId : recipeIds) {
            String detail = mvc.perform(get("/api/recipes/" + recipeId)).andReturn().getResponse().getContentAsString();
            List<String> diets = JsonPath.read(detail, "$.diets");
            assertThat(diets).contains("VEGETARIAN");
        }

        int planId = JsonPath.read(plan, "$.id");
        int itemId = JsonPath.read(plan, "$.shopping.aisles[0].items[0].id");
        String itemName = JsonPath.read(plan, "$.shopping.aisles[0].items[0].name");
        mvc.perform(auth(json(put("/api/plans/" + planId + "/shopping/" + itemId), """
                {"checked": true}"""), token))
                .andExpect(jsonPath("$.shopping.checked").value(1));
        String pantry = mvc.perform(auth(get("/api/pantry"), token)).andReturn().getResponse().getContentAsString();
        List<String> names = JsonPath.read(pantry, "$[*].name");
        assertThat(names).contains(itemName);

        mvc.perform(auth(get("/api/plans/2026-12-09"), token))  // any day of that week
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(planId));
    }

    // ---- helpers ----

    private String register(String name) throws Exception {
        String body = mvc.perform(json(post("/api/auth/register"), """
                {"email": "%s-%s@example.com", "password": "motdepasse123", "displayName": "%s"}"""
                .formatted(name.toLowerCase(), UUID.randomUUID(), name)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private long ingredientId(String name) throws Exception {
        String body = mvc.perform(get("/api/ingredients").param("q", name)).andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(body, "$[0].id");
        return id;
    }

    private static String recipeJson(String title, String visibility, long ingredientId, String unit) {
        return """
                {"title": "%s", "description": "Test", "servings": 2, "prepMinutes": 10, "cookMinutes": 20,
                 "difficulty": "EASY", "cost": "CHEAP", "visibility": "%s",
                 "ingredients": [{"ingredientId": %d, "quantity": 300, "unit": "%s", "optional": false}],
                 "steps": ["Cuire."], "tags": ["Test"]}""".formatted(title, visibility, ingredientId, unit);
    }

    private static String pantryJson(long ingredientId, String quantity, String unit) {
        return """
                {"ingredientId": %d, "quantity": %s, "unit": "%s"}""".formatted(ingredientId, quantity, unit);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) {
        return request.header("Authorization", "Bearer " + token);
    }
}
