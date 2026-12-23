package com.example.activitestunisie.ui.catalogue;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.activitestunisie.R;
import com.example.activitestunisie.data.model.Category;
import com.example.activitestunisie.databinding.ItemCategoryChipBinding;
import java.util.ArrayList;
import java.util.List;

public class CategoryChipAdapter extends RecyclerView.Adapter<CategoryChipAdapter.ViewHolder> {
    private final Context context;
    private final List<Category> categories = new ArrayList<>();
    private Integer selectedCategoryId = null; // null = "Toutes"
    private OnCategoryClickListener listener;

    public interface OnCategoryClickListener {
        void onCategoryClick(Integer categoryId);
    }

    public CategoryChipAdapter(Context context, OnCategoryClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setCategories(List<Category> list) {
        this.categories.clear();
        this.categories.add(new Category(0, context.getString(R.string.all_categories), ""));
        if (list != null) {
            this.categories.addAll(list);
        }
        notifyDataSetChanged();
    }

    public void setSelectedCategory(Integer categoryId) {
        this.selectedCategoryId = categoryId;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCategoryChipBinding binding = ItemCategoryChipBinding.inflate(LayoutInflater.from(context), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Category cat = categories.get(position);
        holder.binding.chipCategory.setText(cat.getNom());

        boolean isSelected = (selectedCategoryId == null && cat.getId() == 0) || (selectedCategoryId != null && selectedCategoryId == cat.getId());
        holder.binding.chipCategory.setChecked(isSelected);

        holder.binding.chipCategory.setOnClickListener(v -> {
            Integer newSelected = cat.getId() == 0 ? null : cat.getId();
            setSelectedCategory(newSelected);
            if (listener != null) {
                listener.onCategoryClick(newSelected);
            }
        });
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ItemCategoryChipBinding binding;
        ViewHolder(ItemCategoryChipBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
