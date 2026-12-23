package com.example.activitestunisie.ui.profil;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;
import com.bumptech.glide.Glide;
import com.example.activitestunisie.R;
import com.example.activitestunisie.data.model.User;
import com.example.activitestunisie.data.repository.AppRepository;
import com.example.activitestunisie.data.repository.ResultCallback;
import com.example.activitestunisie.databinding.FragmentProfilBinding;
import com.example.activitestunisie.ui.admin.AdminActivity;
import com.example.activitestunisie.ui.auth.AuthActivity;
import com.example.activitestunisie.util.SessionManager;
import com.google.android.material.snackbar.Snackbar;

public class ProfilFragment extends Fragment {
    private FragmentProfilBinding binding;
    private AppRepository repository;
    private SessionManager sessionManager;
    private User currentUser;
    private String photoPath = null;

    private boolean isViewAvailable() {
        return isAdded() && binding != null && getView() != null;
    }

    private final ActivityResultLauncher<String> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && isViewAvailable()) {
                    photoPath = uri.toString();
                    Glide.with(this).load(uri).into(binding.ivProfilPhoto);
                    updateProfilePhoto();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentProfilBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = AppRepository.getInstance(requireContext());
        sessionManager = SessionManager.getInstance(requireContext());
        currentUser = sessionManager.getUser();

        if (currentUser == null) {
            startActivity(new Intent(requireContext(), AuthActivity.class));
            return;
        }

        bindUserData();
        setupActions();
    }

    private void bindUserData() {
        if (!isViewAvailable()) return;
        binding.tvProfilName.setText(currentUser.getNomComplet());
        binding.tvProfilEmail.setText(currentUser.getEmail());
        binding.tvProfilRole.setText(currentUser.getRole().toUpperCase());

        binding.etProfilName.setText(currentUser.getNomComplet());
        binding.etProfilEmail.setText(currentUser.getEmail());
        binding.etProfilPhone.setText(currentUser.getTelephone());

        if (currentUser.getPhoto() != null && !currentUser.getPhoto().isEmpty()) {
            Glide.with(this).load(currentUser.getPhoto()).into(binding.ivProfilPhoto);
        }

        if (currentUser.isAdmin()) {
            binding.btnAdminSection.setVisibility(View.VISIBLE);
            binding.btnAdminSection.setOnClickListener(v -> {
                startActivity(new Intent(requireContext(), AdminActivity.class));
            });
        }

        binding.switchDarkMode.setChecked(sessionManager.isNightMode());
        binding.switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sessionManager.setNightMode(isChecked);
            AppCompatDelegate.setDefaultNightMode(isChecked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        });
    }

    private void setupActions() {
        binding.btnChangePhoto.setOnClickListener(v -> galleryLauncher.launch("image/*"));

        binding.btnSaveProfile.setOnClickListener(v -> {
            if (!isViewAvailable()) return;
            String name = binding.etProfilName.getText() != null ? binding.etProfilName.getText().toString().trim() : "";
            String email = binding.etProfilEmail.getText() != null ? binding.etProfilEmail.getText().toString().trim() : "";
            String phone = binding.etProfilPhone.getText() != null ? binding.etProfilPhone.getText().toString().trim() : "";

            if (name.isEmpty() || email.isEmpty() || phone.isEmpty()) {
                Snackbar.make(binding.getRoot(), "Veuillez remplir tous les champs.", Snackbar.LENGTH_SHORT).show();
                return;
            }

            repository.updateProfile(name, email, phone, photoPath, new ResultCallback<User>() {
                @Override
                public void onSuccess(User user) {
                    if (!isViewAvailable()) return;
                    currentUser = user;
                    bindUserData();
                    Snackbar.make(binding.getRoot(), "Profil mis à jour !", Snackbar.LENGTH_SHORT).show();
                }

                @Override
                public void onError(String errorMessage) {
                    if (!isViewAvailable()) return;
                    Snackbar.make(binding.getRoot(), errorMessage, Snackbar.LENGTH_LONG).show();
                }
            });
        });

        binding.btnChangePassword.setOnClickListener(v -> {
            if (!isViewAvailable()) return;
            String oldPwd = binding.etOldPassword.getText() != null ? binding.etOldPassword.getText().toString().trim() : "";
            String newPwd = binding.etNewPassword.getText() != null ? binding.etNewPassword.getText().toString().trim() : "";

            if (oldPwd.isEmpty() || newPwd.isEmpty()) {
                Snackbar.make(binding.getRoot(), "Veuillez saisir les deux mots de passe.", Snackbar.LENGTH_SHORT).show();
                return;
            }

            repository.changePassword(oldPwd, newPwd, new ResultCallback<Boolean>() {
                @Override
                public void onSuccess(Boolean data) {
                    if (!isViewAvailable()) return;
                    binding.etOldPassword.setText("");
                    binding.etNewPassword.setText("");
                    Snackbar.make(binding.getRoot(), "Mot de passe changé avec succès !", Snackbar.LENGTH_SHORT).show();
                }

                @Override
                public void onError(String errorMessage) {
                    if (!isViewAvailable()) return;
                    Snackbar.make(binding.getRoot(), errorMessage, Snackbar.LENGTH_LONG).show();
                }
            });
        });

        binding.btnLogout.setOnClickListener(v -> {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Déconnexion")
                    .setMessage("Voulez-vous vraiment vous déconnecter ?")
                    .setPositiveButton("Oui", (dialog, which) -> {
                        repository.logout(new ResultCallback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean data) {
                                Intent intent = new Intent(requireContext(), AuthActivity.class);
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                startActivity(intent);
                                if (getActivity() != null) getActivity().finish();
                            }

                            @Override
                            public void onError(String errorMessage) {}
                        });
                    })
                    .setNegativeButton("Non", null)
                    .show();
        });
    }

    private void updateProfilePhoto() {
        if (currentUser == null || photoPath == null) return;
        repository.updateProfile(currentUser.getNomComplet(), currentUser.getEmail(), currentUser.getTelephone(), photoPath, new ResultCallback<User>() {
            @Override
            public void onSuccess(User user) {
                if (!isViewAvailable()) return;
                currentUser = user;
                Snackbar.make(binding.getRoot(), "Photo mise à jour", Snackbar.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String errorMessage) {}
        });
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
