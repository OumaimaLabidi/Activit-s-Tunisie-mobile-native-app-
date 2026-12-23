package com.example.activitestunisie.ui.admin;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.example.activitestunisie.data.repository.AppRepository;
import com.example.activitestunisie.data.repository.ResultCallback;
import com.example.activitestunisie.databinding.ActivityAdminBinding;
import com.google.android.material.snackbar.Snackbar;

public class AdminActivity extends AppCompatActivity {
    private ActivityAdminBinding binding;
    private AppRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = AppRepository.getInstance(this);

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.btnAddCat.setOnClickListener(v -> handleAddCategory());
    }

    private void handleAddCategory() {
        String nom = binding.etCatName.getText() != null ? binding.etCatName.getText().toString().trim() : "";
        String desc = binding.etCatDesc.getText() != null ? binding.etCatDesc.getText().toString().trim() : "";

        if (nom.isEmpty()) {
            Snackbar.make(binding.getRoot(), "Le nom de la catégorie est obligatoire.", Snackbar.LENGTH_SHORT).show();
            return;
        }

        repository.addCategoryAdmin(nom, desc, new ResultCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean data) {
                if (isFinishing() || isDestroyed()) return;
                binding.etCatName.setText("");
                binding.etCatDesc.setText("");
                Snackbar.make(binding.getRoot(), "Catégorie ajoutée avec succès !", Snackbar.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                Snackbar.make(binding.getRoot(), errorMessage, Snackbar.LENGTH_LONG).show();
            }
        });
    }
}
