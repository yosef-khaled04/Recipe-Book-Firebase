package com.example.testapplication.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.example.testapplication.databinding.ItemRecipeBinding;
import com.example.testapplication.models.Recipe;
import java.util.List;

public class RecipeAdapter extends RecyclerView.Adapter<RecipeAdapter.RecipeViewHolder> {

    private List<Recipe> recipes;
    private OnRecipeClickListener listener;
    private boolean showActions;

    public interface OnRecipeClickListener {
        void onRecipeClick(Recipe recipe);
        void onEditClick(Recipe recipe);
        void onDeleteClick(Recipe recipe);
    }

    public RecipeAdapter(List<Recipe> recipes, OnRecipeClickListener listener, boolean showActions) {
        this.recipes = recipes;
        this.listener = listener;
        this.showActions = showActions;
    }

    @NonNull
    @Override
    public RecipeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemRecipeBinding binding = ItemRecipeBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new RecipeViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull RecipeViewHolder holder, int position) {
        Recipe recipe = recipes.get(position);
        holder.bind(recipe);
    }

    @Override
    public int getItemCount() {
        return recipes.size();
    }

    class RecipeViewHolder extends RecyclerView.ViewHolder {
        private ItemRecipeBinding binding;

        public RecipeViewHolder(ItemRecipeBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Recipe recipe) {
            binding.tvTitle.setText(recipe.getTitle());
            binding.tvCategory.setText(recipe.getCategory());

            // عرض اسم وصورة صاحب الوصفة
            binding.tvCreatorName.setText(recipe.getCreatorName());
            if (recipe.getCreatorImage() != null && !recipe.getCreatorImage().isEmpty()) {
                Glide.with(itemView.getContext())
                        .load(recipe.getCreatorImage())
                        .circleCrop()
                        .placeholder(android.R.drawable.ic_menu_myplaces)
                        .error(android.R.drawable.ic_menu_myplaces)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .into(binding.ivCreator);
            } else {
                // نلغي أي تحميل قديم عشان ما تطلع صورة وصفة ثانية بالغلط
                Glide.with(itemView.getContext()).clear(binding.ivCreator);
                binding.ivCreator.setImageResource(android.R.drawable.ic_menu_myplaces);
            }

            // تحميل صورة الوصفة باستخدام Glide
            if (recipe.getImageUrl() != null && !recipe.getImageUrl().isEmpty()) {
                Glide.with(itemView.getContext())
                        .load(recipe.getImageUrl())
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .error(android.R.drawable.ic_menu_gallery)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .transition(DrawableTransitionOptions.withCrossFade())
                        .into(binding.ivRecipe);
            } else {
                // نلغي أي تحميل قديم عشان ما تطلع صورة وصفة ثانية بالغلط
                Glide.with(itemView.getContext()).clear(binding.ivRecipe);
                binding.ivRecipe.setImageResource(android.R.drawable.ic_menu_gallery);
            }

            if (showActions) {
                binding.btnEdit.setVisibility(View.VISIBLE);
                binding.btnDelete.setVisibility(View.VISIBLE);
            } else {
                binding.btnEdit.setVisibility(View.GONE);
                binding.btnDelete.setVisibility(View.GONE);
            }

            itemView.setOnClickListener(v -> listener.onRecipeClick(recipe));
            binding.btnEdit.setOnClickListener(v -> listener.onEditClick(recipe));
            binding.btnDelete.setOnClickListener(v -> listener.onDeleteClick(recipe));
        }
    }
}