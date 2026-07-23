package com.example.testapplication.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.testapplication.adapters.RecipeAdapter;
import com.example.testapplication.databinding.ActivityProfileBinding;
import com.example.testapplication.models.Recipe;
import com.example.testapplication.models.User;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class ProfileActivity extends AppCompatActivity implements RecipeAdapter.OnRecipeClickListener {

    private ActivityProfileBinding binding;
    private RecipeAdapter adapter;
    private List<Recipe> userRecipes = new ArrayList<>();
    private FirebaseAuth auth;
    private FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        binding.btnLogout.setOnClickListener(v -> {
            // تنفيذ تسجيل الخروج الفعلي من Firebase
            auth.signOut();
            Toast.makeText(this, "Logged out", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(this, LoginActivity.class);
            // تنظيف الـ back stack لمنع العودة للملف الشخصي بعد تسجيل الخروج
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        fetchUserData();
        setupRecyclerView();
        fetchUserRecipes();
    }

    private void fetchUserData() {
        String uid = auth.getUid();
        if (uid != null) {
            // جلب بيانات المستخدم الحالي من مجموعة "users"
            firestore.collection("users").document(uid).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            User user = documentSnapshot.toObject(User.class);
                            if (user != null) {
                                // عرض الاسم والإيميل الحقيقيين في الواجهة
                                binding.tvName.setText(user.getName());
                                binding.tvEmail.setText(user.getEmail());

                                // عرض صورة البروفايل باستخدام Glide
                                if (user.getImageUrl() != null && !user.getImageUrl().isEmpty()) {
                                    Glide.with(ProfileActivity.this)
                                            .load(user.getImageUrl())
                                            .circleCrop()
                                            .into(binding.ivProfile);
                                }
                            }
                        }
                    })
                    .addOnFailureListener(e -> {
                        // إظهار رسالة خطأ في حال فشل جلب بيانات المستخدم من Firestore
                        Toast.makeText(this, "Error fetching user data: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        }
    }

    private void fetchUserRecipes() {
        String uid = auth.getUid();
        if (uid != null) {
            // جلب الوصفات التي قام المستخدم الحالي بإنشائها فقط
            firestore.collection("recipes")
                    .whereEqualTo("creatorId", uid)
                    .addSnapshotListener((value, error) -> {
                        if (error != null) return;
                        if (value != null) {
                            userRecipes.clear();
                            for (QueryDocumentSnapshot doc : value) {
                                userRecipes.add(doc.toObject(Recipe.class));
                            }
                            adapter.notifyDataSetChanged();
                        }
                    });
        }
    }

    private void setupRecyclerView() {
        // تهيئة الـ RecyclerView مع قائمة فارغة
        adapter = new RecipeAdapter(userRecipes, this, true);
        binding.rvMyRecipes.setLayoutManager(new LinearLayoutManager(this));
        binding.rvMyRecipes.setAdapter(adapter);
    }

    @Override
    public void onRecipeClick(Recipe recipe) {
        Intent intent = new Intent(this, RecipeDetailsActivity.class);
        intent.putExtra("recipe", recipe);
        startActivity(intent);
    }

    @Override
    public void onEditClick(Recipe recipe) {
        Intent intent = new Intent(this, AddRecipeActivity.class);
        intent.putExtra("recipe", recipe);
        startActivity(intent);
    }

    @Override
    public void onDeleteClick(Recipe recipe) {
        // تنفيذ الحذف الفعلي من Firestore
        firestore.collection("recipes").document(recipe.getRecipeId())
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Recipe deleted successfully", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error deleting: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
