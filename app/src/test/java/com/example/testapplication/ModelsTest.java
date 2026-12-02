package com.example.testapplication;

import com.example.testapplication.models.Recipe;
import com.example.testapplication.models.User;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ModelsTest {

    @Test
    public void recipe_constructorSetsAllFields() {
        List<String> ingredients = Arrays.asList("Rice", "Chicken", "Salt");
        List<String> steps = Arrays.asList("Wash the rice", "Cook the chicken");

        Recipe recipe = new Recipe("r1", "Maqluba", ingredients, steps, "Main",
                "https://video.example", "https://image.example",
                "u1", "Yosef", "https://avatar.example", 1700000000000L);

        assertEquals("r1", recipe.getRecipeId());
        assertEquals("Maqluba", recipe.getTitle());
        assertEquals(3, recipe.getIngredients().size());
        assertEquals(2, recipe.getSteps().size());
        assertEquals("Main", recipe.getCategory());
        assertEquals("https://video.example", recipe.getVideoUrl());
        assertEquals("https://image.example", recipe.getImageUrl());
        assertEquals("u1", recipe.getCreatorId());
        assertEquals("Yosef", recipe.getCreatorName());
        assertEquals("https://avatar.example", recipe.getCreatorImage());
        assertEquals(1700000000000L, recipe.getTimestamp());
    }

    @Test
    public void recipe_emptyConstructorStartsEmpty() {
        Recipe recipe = new Recipe();

        assertNull(recipe.getRecipeId());
        assertNull(recipe.getTitle());
        assertNull(recipe.getIngredients());
        assertEquals(0L, recipe.getTimestamp());
    }

    @Test
    public void recipe_settersUpdateValues() {
        Recipe recipe = new Recipe();
        recipe.setTitle("Musakhan");
        recipe.setCategory("Dinner");
        recipe.setSteps(Arrays.asList("Bake the bread"));
        recipe.setTimestamp(42L);

        assertEquals("Musakhan", recipe.getTitle());
        assertEquals("Dinner", recipe.getCategory());
        assertEquals("Bake the bread", recipe.getSteps().get(0));
        assertEquals(42L, recipe.getTimestamp());
    }

    @Test
    public void user_constructorSetsAllFields() {
        User user = new User("u1", "Yosef", "yosef@example.com", "Palestine", "https://img.example");

        assertEquals("u1", user.getUserId());
        assertEquals("Yosef", user.getName());
        assertEquals("yosef@example.com", user.getEmail());
        assertEquals("Palestine", user.getCountry());
        assertEquals("https://img.example", user.getImageUrl());
    }

    @Test
    public void user_settersUpdateValues() {
        User user = new User();
        user.setName("Ahmad");
        user.setEmail("ahmad@example.com");

        assertEquals("Ahmad", user.getName());
        assertEquals("ahmad@example.com", user.getEmail());
        assertNull(user.getCountry());
    }
}