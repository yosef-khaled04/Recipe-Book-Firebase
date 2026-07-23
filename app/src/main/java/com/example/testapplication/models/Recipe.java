package com.example.testapplication.models;

import java.io.Serializable;
import java.util.List;

public class Recipe implements Serializable {
    private String recipeId;
    private String title;
    private List<String> ingredients;
    private List<String> steps;
    private String category;
    private String videoUrl;
    private String imageUrl;
    private String creatorId;
    private String creatorName;
    private String creatorImage; // إضافة حقل صورة صاحب الوصفة
    private long timestamp;

    public Recipe() {
    }

    public Recipe(String recipeId, String title, List<String> ingredients, List<String> steps, String category, String videoUrl, String imageUrl, String creatorId, String creatorName, String creatorImage, long timestamp) {
        this.recipeId = recipeId;
        this.title = title;
        this.ingredients = ingredients;
        this.steps = steps;
        this.category = category;
        this.videoUrl = videoUrl;
        this.imageUrl = imageUrl;
        this.creatorId = creatorId;
        this.creatorName = creatorName;
        this.creatorImage = creatorImage;
        this.timestamp = timestamp;
    }

    // Getters and Setters
    public String getRecipeId() { return recipeId; }
    public void setRecipeId(String recipeId) { this.recipeId = recipeId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public List<String> getIngredients() { return ingredients; }
    public void setIngredients(List<String> ingredients) { this.ingredients = ingredients; }

    public List<String> getSteps() { return steps; }
    public void setSteps(List<String> steps) { this.steps = steps; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getVideoUrl() { return videoUrl; }
    public void setVideoUrl(String videoUrl) { this.videoUrl = videoUrl; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getCreatorId() { return creatorId; }
    public void setCreatorId(String creatorId) { this.creatorId = creatorId; }

    public String getCreatorName() { return creatorName; }
    public void setCreatorName(String creatorName) { this.creatorName = creatorName; }

    public String getCreatorImage() { return creatorImage; }
    public void setCreatorImage(String creatorImage) { this.creatorImage = creatorImage; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
