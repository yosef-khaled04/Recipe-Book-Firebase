package com.example.testapplication.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.testapplication.databinding.ActivityAddRecipeBinding;
import com.example.testapplication.models.Recipe;
import com.example.testapplication.utils.SupabaseManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class AddRecipeActivity extends AppCompatActivity {

    private ActivityAddRecipeBinding binding;
    private Recipe editRecipe;
    private FirebaseFirestore firestore;
    private Uri selectedImageUri;
    private List<String> categoriesList;

    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    selectedImageUri = result.getData().getData();
                    Glide.with(this).load(selectedImageUri).into(binding.ivRecipe);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddRecipeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());


        firestore = FirebaseFirestore.getInstance();

        setupCategorySpinner();

        editRecipe = (Recipe) getIntent().getSerializableExtra("recipe"); //جديدة

        if (editRecipe != null) {
            binding.toolbar.setTitle("Edit Recipe");
            prefillFields();
        }

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        binding.btnPickImage.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            imagePickerLauncher.launch(intent);
        });

        binding.btnSave.setOnClickListener(v -> {
            saveRecipe();
        });
    }

    private void setupCategorySpinner() {
        categoriesList = new ArrayList<>(Arrays.asList("Breakfast", "Lunch", "Dinner", "Dessert", "Drinks", "Other (Add New)"));
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, categoriesList);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerCategory.setAdapter(adapter);

        binding.spinnerCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // إظهار حقل الإدخال اليدوي فقط إذا تم اختيار "Other"
                if (categoriesList.get(position).equals("Other (Add New)")) {
                    binding.tlCustomCategory.setVisibility(View.VISIBLE);
                } else {
                    binding.tlCustomCategory.setVisibility(View.GONE);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void prefillFields() {
        binding.etTitle.setText(editRecipe.getTitle());
        binding.etVideoUrl.setText(editRecipe.getVideoUrl());

        // محاولة تحديد التصنيف الصحيح في الـ Spinner
        int position = categoriesList.indexOf(editRecipe.getCategory());
        if (position != -1) {
            binding.spinnerCategory.setSelection(position);
        } else {
            // إذا كان تصنيف مخصص، نختار Other ونظهر الحقل اليدوي
            binding.spinnerCategory.setSelection(categoriesList.size() - 1);
            binding.tlCustomCategory.setVisibility(View.VISIBLE);
            binding.etCustomCategory.setText(editRecipe.getCategory());
        }

        if (editRecipe.getImageUrl() != null && !editRecipe.getImageUrl().isEmpty()) {
            Glide.with(this).load(editRecipe.getImageUrl()).into(binding.ivRecipe);
        }

        if (editRecipe.getIngredients() != null) {
            binding.etIngredients.setText(String.join(", ", editRecipe.getIngredients()));
        }
        if (editRecipe.getSteps() != null) {
            binding.etSteps.setText(String.join(", ", editRecipe.getSteps()));
        }
    }

    private void saveRecipe() {
        String title = binding.etTitle.getText().toString().trim();
        String videoUrl = binding.etVideoUrl.getText().toString().trim();
        String ingredientsRaw = binding.etIngredients.getText().toString().trim();
        String stepsRaw = binding.etSteps.getText().toString().trim();

        // جلب التصنيف من السبينر أو الحقل اليدوي
        String category;
        String selectedInSpinner = binding.spinnerCategory.getSelectedItem().toString();
        if (selectedInSpinner.equals("Other (Add New)")) {
            category = binding.etCustomCategory.getText().toString().trim();
        } else {
            category = selectedInSpinner;
        }

        if (title.isEmpty()) {
            Toast.makeText(this, "Title is required", Toast.LENGTH_SHORT).show();
            return;
        }

        if (category.isEmpty()) {
            Toast.makeText(this, "Category is required", Toast.LENGTH_SHORT).show();
            return;
        }

        List<String> ingredientsList = new ArrayList<>();
        if (!ingredientsRaw.isEmpty()) {
            for (String s : ingredientsRaw.split(",")) {
                if (!s.trim().isEmpty()) ingredientsList.add(s.trim());
            }
        }

        List<String> stepsList = new ArrayList<>();
        if (!stepsRaw.isEmpty()) {
            for (String s : stepsRaw.split(",")) {
                if (!s.trim().isEmpty()) stepsList.add(s.trim());
            }
        }

        // من هون بيبلّش الرفع والحفظ: نعطّل الزر ونظهر الـ Progress
        setLoading(true);

        if (selectedImageUri != null) {
            SupabaseManager.uploadImage(this, selectedImageUri, new SupabaseManager.UploadCallback() {
                @Override
                public void onSuccess(String imageUrl) {
                    processRecipeData(title, category, videoUrl, ingredientsList, stepsList, imageUrl);
                }

                @Override
                public void onFailure(String error) {
                    // الرفع فشل: ما بنحفظ الوصفة، وبنخلي المستخدم يعيد المحاولة
                    Log.e("AddRecipe", "Image upload failed: " + error);
                    if (isFinishing() || isDestroyed()) return;
                    setLoading(false);
                    new AlertDialog.Builder(AddRecipeActivity.this)
                            .setTitle("Upload failed")
                            .setMessage("The image could not be uploaded, so the recipe was not saved. Check your internet and try again.")
                            .setPositiveButton("Retry", (dialog, which) -> saveRecipe())
                            .setNegativeButton("Cancel", null)
                            .show();
                }
            });
        } else {
            processRecipeData(title, category, videoUrl, ingredientsList, stepsList, editRecipe != null ? editRecipe.getImageUrl() : "");
        }
    }

    private void processRecipeData(String title, String category, String videoUrl, List<String> ingredientsList, List<String> stepsList, String imageUrl) {
        if (editRecipe == null) {
            FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
            if (currentUser == null) {
                setLoading(false);
                Toast.makeText(this, "Please log in again", Toast.LENGTH_SHORT).show();
                return;
            }

            String uid = currentUser.getUid();
            firestore.collection("users").document(uid).get().addOnSuccessListener(documentSnapshot -> {
                String creatorName = documentSnapshot.getString("name");
                String creatorImage = documentSnapshot.getString("imageUrl"); // جلب صورة البروفايل للناشر

                if (creatorName == null) creatorName = "Anonymous";
                if (creatorImage == null) creatorImage = "";

                String newRecipeId = UUID.randomUUID().toString();
                Recipe newRecipe = new Recipe(newRecipeId, title, ingredientsList, stepsList, category, videoUrl, imageUrl, uid, creatorName, creatorImage, System.currentTimeMillis());
                uploadRecipe(newRecipeId, newRecipe);
            }).addOnFailureListener(e -> {
                setLoading(false);
                Toast.makeText(AddRecipeActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
        } else {
            editRecipe.setTitle(title);
            editRecipe.setCategory(category);
            editRecipe.setVideoUrl(videoUrl);
            editRecipe.setIngredients(ingredientsList);
            editRecipe.setSteps(stepsList);
            editRecipe.setImageUrl(imageUrl);
            uploadRecipe(editRecipe.getRecipeId(), editRecipe);
        }
    }

    private void uploadRecipe(String recipeId, Recipe recipe) {
        // ميثود مساعدة لحفظ أو تحديث الوصفة في مجموعة "recipes"
        firestore.collection("recipes").document(recipeId).set(recipe)
                .addOnSuccessListener(aVoid -> {
                    String message = (editRecipe == null) ? "Recipe added successfully" : "Recipe updated successfully";
                    Toast.makeText(AddRecipeActivity.this, message, Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(AddRecipeActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // بتعطّل الأزرار وبتظهر الـ Progress وقت الرفع والحفظ، وبترجّعهم لما يخلص أو يفشل
    private void setLoading(boolean loading) {
        binding.btnSave.setEnabled(!loading);
        binding.btnPickImage.setEnabled(!loading);
        binding.btnSave.setText(loading ? "Saving..." : "Save Recipe");
        binding.progressSave.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}