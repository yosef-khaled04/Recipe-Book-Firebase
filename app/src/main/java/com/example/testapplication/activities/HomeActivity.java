package com.example.testapplication.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.testapplication.R;
import com.example.testapplication.adapters.RecipeAdapter;
import com.example.testapplication.databinding.ActivityHomeBinding;
import com.example.testapplication.models.Recipe;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import android.text.Editable;
import android.text.TextWatcher;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class HomeActivity extends AppCompatActivity implements RecipeAdapter.OnRecipeClickListener {

    private ActivityHomeBinding binding;
    private RecipeAdapter adapter;
    private List<Recipe> allRecipes = new ArrayList<>(); // القائمة الكاملة لكل الوصفات
    private List<Recipe> filteredList = new ArrayList<>(); // القائمة التي تظهر بعد الفلترة
    private FirebaseFirestore firestore;
    private String currentCategory = "All"; // التصنيف المختار حاليا الديفلتً
    private String currentSearchQuery = ""; // نص البحث الحالي الديفلت
    private boolean isDataLoaded = false; // بتصير true بعد أول ما توصل البيانات من Firestore

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firestore = FirebaseFirestore.getInstance();

        setupRecyclerView();
        setupTabsListener();
        setupSearchListener();
        fetchRecipesFromFirestore();

        binding.btnProfile.setOnClickListener(v -> {
            startActivity(new Intent(this, ProfileActivity.class));
        });

        binding.fabAdd.setOnClickListener(v -> {
            startActivity(new Intent(this, AddRecipeActivity.class));
        });
    }

    private void setupSearchListener() {
        // إضافة مستمع لتغيير النص في حقل البحث
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s.toString().trim();
                // تحديث الفلترة بناءً على التصنيف والبحث معاً
                filterRecipes(currentCategory, currentSearchQuery);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupTabsListener() {
        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentCategory = tab.getText().toString();
                filterRecipes(currentCategory, currentSearchQuery);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void fetchRecipesFromFirestore() {
        // جلب البيانات من Firestore بشكل حي (Real-time)
        firestore.collection("recipes").addSnapshotListener((value, error) -> {
            if (error != null) {
                Toast.makeText(this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                return;
            }

            if (value != null) {
                isDataLoaded = true;
                allRecipes.clear();
                Set<String> categories = new HashSet<>();

                // تحويل البيانات القادمة إلى كائنات Recipe
                for (QueryDocumentSnapshot doc : value) {
                    Recipe recipe = doc.toObject(Recipe.class);
                    allRecipes.add(recipe);
                    if (recipe.getCategory() != null && !recipe.getCategory().isEmpty()) {
                        categories.add(recipe.getCategory());
                    }
                }

                // تحديث الـ TabLayout ديناميكياً بناءً على التصنيفات الموجودة
                updateTabs(categories);
                // إعادة تطبيق الفلترة الحالية (تصنيف + بحث)
                filterRecipes(currentCategory, currentSearchQuery);
            }
        });
    }

    private void updateTabs(Set<String> categories) {
        // حفظ اسم التاب المختار حالياً قبل مسح التابات
        String selected = currentCategory;

        binding.tabLayout.removeAllTabs();
        // التاب الأول دائماً "All"
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("All"));

        // إضافة التصنيفات الفريدة المجلوبة من Firestore
        for (String category : categories) {
            binding.tabLayout.addTab(binding.tabLayout.newTab().setText(category));
        }

        // محاولة استرجاع التحديد للتاب الذي كان مختاراً، أو الرجوع لـ "All" كحالة افتراضية
        boolean found = false;
        for (int i = 0; i < binding.tabLayout.getTabCount(); i++) {
            TabLayout.Tab tab = binding.tabLayout.getTabAt(i);
            if (tab != null && tab.getText() != null && tab.getText().equals(selected)) {
                tab.select();
                found = true;
                break;
            }
        }

        // إذا اختفى التصنيف المختار (مثلاً بعد حذف آخر وصفة فيه)، نعود لتحديد "All"
        if (!found && binding.tabLayout.getTabCount() > 0) {
            binding.tabLayout.getTabAt(0).select();
            currentCategory = "All";
        }
    }

    private void filterRecipes(String category, String query) {
        filteredList.clear();

        // تحويل نص البحث إلى حروف صغيرة للمقارنة غير الحساسة لحالة الأحرف
        String lowerCaseQuery = query.toLowerCase();

        for (Recipe recipe : allRecipes) {
            // التحقق من مطابقة التصنيف
            boolean matchesCategory = category.equals("All") || category.equals(recipe.getCategory());

            // التحقق من مطابقة نص البحث لعنوان الوصفة
            boolean matchesSearch = query.isEmpty() ||
                    (recipe.getTitle() != null && recipe.getTitle().toLowerCase().contains(lowerCaseQuery));

            // إضافة الوصفة فقط إذا حققت الشرطين معاً
            if (matchesCategory && matchesSearch) {
                filteredList.add(recipe);
            }
        }

        // إبلاغ المحول (Adapter) بأن البيانات تغيرت لتحديث الواجهة
        adapter.notifyDataSetChanged();
        updateEmptyState();
    }

    private void updateEmptyState() {
        // ما بنعرض الرسالة قبل ما توصل البيانات أول مرة، عشان ما تطلع لثانية وتختفي
        boolean showEmpty = isDataLoaded && filteredList.isEmpty();
        binding.layoutEmpty.setVisibility(showEmpty ? View.VISIBLE : View.GONE);
        binding.rvRecipes.setVisibility(showEmpty ? View.GONE : View.VISIBLE);

        if (showEmpty) {
            // إذا في بحث أو تصنيف مختار: "جرّب كلمة ثانية"، غير هيك: "ضيف أول وصفة"
            boolean isFiltering = !currentSearchQuery.isEmpty() || !currentCategory.equals("All");
            binding.tvEmptyMessage.setText(isFiltering ? R.string.empty_message_search : R.string.empty_message_none);
        }
    }

    private void setupRecyclerView() {
        // تهيئة الـ RecyclerView مع قائمة فارغة في البداية
        adapter = new RecipeAdapter(filteredList, this, false);
        binding.rvRecipes.setLayoutManager(new LinearLayoutManager(this));
        binding.rvRecipes.setAdapter(adapter);
    }

    @Override
    public void onRecipeClick(Recipe recipe) {
        Intent intent = new Intent(this, RecipeDetailsActivity.class);
        intent.putExtra("recipe", recipe);
        startActivity(intent);
    }

    @Override
    public void onEditClick(Recipe recipe) {
        // Not shown in Home
    }

    @Override
    public void onDeleteClick(Recipe recipe) {
        // Not shown in Home
    }
}