package com.example.testapplication.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.example.testapplication.databinding.ActivityRecipeDetailsBinding;
import com.example.testapplication.models.Recipe;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class RecipeDetailsActivity extends AppCompatActivity {

    private ActivityRecipeDetailsBinding binding;
    private Recipe recipe;
    private FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRecipeDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firestore = FirebaseFirestore.getInstance();

        recipe = (Recipe) getIntent().getSerializableExtra("recipe");

        if (recipe != null) {
            displayRecipe();
        }

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        binding.btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddRecipeActivity.class);
            intent.putExtra("recipe", recipe);
            startActivity(intent);
        });

        binding.btnDelete.setOnClickListener(v -> {
            showDeleteConfirmation();
        });

        binding.btnWatchVideo.setOnClickListener(v -> {
            // راح نتحقق من وجود رابط فيديو قبل محاولة الفتح
            if (recipe.getVideoUrl() != null && !recipe.getVideoUrl().isEmpty()) {
                try {
                    // فتح رابط اليوتيوب في المتصفح أو حتى تطبيق اليوتيوب ,الموجود
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(recipe.getVideoUrl()));
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(this, "Could not open video URL", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "No video URL available for this recipe", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void displayRecipe() {
        binding.tvTitle.setText(recipe.getTitle());
        binding.chipCategory.setText(recipe.getCategory());

        // تحميل صورة الوصفة في شاشة التفاصيل باستخدام Glide
        if (recipe.getImageUrl() != null && !recipe.getImageUrl().isEmpty()) {
            Glide.with(this)
                    .load(recipe.getImageUrl())
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_gallery)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .transition(DrawableTransitionOptions.withCrossFade())
                    .into(binding.ivRecipe);
        }

        // التحقق من ملكية الوصفةعشان نضهر (أزرار التعديل والحذف بس لصاحب الوصفة)
        String currentUserId = FirebaseAuth.getInstance().getUid();
        if (currentUserId != null && currentUserId.equals(recipe.getCreatorId())) {
            binding.btnEdit.setVisibility(View.VISIBLE);
            binding.btnDelete.setVisibility(View.VISIBLE);
        } else {
            binding.btnEdit.setVisibility(View.GONE);
            binding.btnDelete.setVisibility(View.GONE);
        }

        if (recipe.getIngredients() != null) {
            binding.tvIngredients.setText(String.join("\n", recipe.getIngredients()));
        }
        if (recipe.getSteps() != null) {
            binding.tvSteps.setText(String.join("\n", recipe.getSteps()));
        }
    }

    private void showDeleteConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Recipe")
                .setMessage("Are you sure you want to delete this recipe?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    // تنفيذ الحذف الفعلي من قاعدة بيانات Firestore
                    firestore.collection("recipes").document(recipe.getRecipeId())
                            .delete()
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "Recipe deleted successfully", Toast.LENGTH_SHORT).show();
                                // إغلاق الشاشة والعودة بعد نجاح عملية الحذف
                                finish();
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(this, "Error deleting recipe: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}