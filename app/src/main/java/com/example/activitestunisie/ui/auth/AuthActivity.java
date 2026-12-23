package com.example.activitestunisie.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import androidx.appcompat.app.AppCompatActivity;
import com.example.activitestunisie.MainActivity;
import com.example.activitestunisie.R;
import com.example.activitestunisie.data.model.Delegation;
import com.example.activitestunisie.data.model.Gouvernorat;
import com.example.activitestunisie.data.model.User;
import com.example.activitestunisie.data.repository.AppRepository;
import com.example.activitestunisie.data.repository.ResultCallback;
import com.example.activitestunisie.databinding.ActivityAuthBinding;
import com.google.android.material.snackbar.Snackbar;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AuthActivity extends AppCompatActivity {
    private ActivityAuthBinding binding;
    private AppRepository repository;
    private boolean isRegisterMode = false;
    private String selectedRole = "participant";

    private final List<Gouvernorat> gouvernoratList = new ArrayList<>();
    private final List<Delegation> delegationList = new ArrayList<>();
    private Integer selectedGouvernoratId = null;
    private Integer selectedDelegationId = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = AppRepository.getInstance(this);

        setupModeToggle();
        setupRoleToggle();
        setupPasswordWatcher();
        setupDropdowns();

        binding.btnSubmit.setOnClickListener(v -> handleSubmit());
    }

    private void setupModeToggle() {
        binding.toggleGroupMode.check(R.id.btnModeLogin);
        binding.toggleGroupMode.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            if (checkedId == R.id.btnModeLogin) {
                setRegisterMode(false);
            } else if (checkedId == R.id.btnModeRegister) {
                setRegisterMode(true);
            }
        });
    }

    private void setRegisterMode(boolean register) {
        this.isRegisterMode = register;
        binding.tvAuthTitle.setText(register ? R.string.title_register : R.string.title_login);
        binding.btnSubmit.setText(register ? R.string.btn_register : R.string.btn_login);

        int visibility = register ? View.VISIBLE : View.GONE;
        binding.layoutRoleSelection.setVisibility(visibility);
        binding.tilFullName.setVisibility(visibility);
        binding.tilPhone.setVisibility(visibility);
        binding.layoutPasswordStrength.setVisibility(visibility);

        if (!register) {
            binding.layoutOrgFields.setVisibility(View.GONE);
        } else {
            updateOrgFieldsVisibility();
        }
    }

    private void setupRoleToggle() {
        binding.toggleGroupRole.check(R.id.btnRoleParticipant);
        binding.toggleGroupRole.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            if (checkedId == R.id.btnRoleParticipant) {
                selectedRole = "participant";
            } else if (checkedId == R.id.btnRoleOrganisateur) {
                selectedRole = "organisateur";
            }
            updateOrgFieldsVisibility();
        });
    }

    private void updateOrgFieldsVisibility() {
        if (isRegisterMode && "organisateur".equals(selectedRole)) {
            binding.layoutOrgFields.setVisibility(View.VISIBLE);
            if (gouvernoratList.isEmpty()) {
                loadGouvernorats();
            }
        } else {
            binding.layoutOrgFields.setVisibility(View.GONE);
        }
    }

    private void setupPasswordWatcher() {
        binding.etPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!isRegisterMode) return;
                int score = calculatePasswordStrength(s.toString());
                binding.pbPasswordStrength.setProgress(score);

                String label;
                if (score < 40) label = "Faible (min 6 car.)";
                else if (score < 75) label = "Moyen";
                else label = "Fort";

                binding.tvPasswordStrength.setText(getString(R.string.password_strength, label));
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private int calculatePasswordStrength(String pwd) {
        if (pwd == null || pwd.length() < 6) return 20;
        int score = 40;
        if (pwd.length() >= 8) score += 20;
        if (pwd.matches(".*[A-Z].*")) score += 15;
        if (pwd.matches(".*[0-9].*")) score += 15;
        if (pwd.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?].*")) score += 10;
        return Math.min(100, score);
    }

    private void setupDropdowns() {
        String[] types = new String[]{"association", "centre", "agence", "independant", "club", "autre"};
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, types);
        binding.actvOrgType.setAdapter(typeAdapter);

        binding.actvOrgGouvernorat.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < gouvernoratList.size()) {
                Gouvernorat g = gouvernoratList.get(position);
                selectedGouvernoratId = g.getId();
                selectedDelegationId = null;
                binding.actvOrgDelegation.setText("", false);
                loadDelegations(selectedGouvernoratId);
            }
        });

        binding.actvOrgDelegation.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < delegationList.size()) {
                Delegation d = delegationList.get(position);
                selectedDelegationId = d.getId();
            }
        });
    }

    private void loadGouvernorats() {
        repository.getGouvernorats(new ResultCallback<List<Gouvernorat>>() {
            @Override
            public void onSuccess(List<Gouvernorat> data) {
                gouvernoratList.clear();
                gouvernoratList.addAll(data);
                ArrayAdapter<Gouvernorat> adapter = new ArrayAdapter<>(AuthActivity.this, android.R.layout.simple_dropdown_item_1line, gouvernoratList);
                binding.actvOrgGouvernorat.setAdapter(adapter);
            }

            @Override
            public void onError(String errorMessage) {}
        });
    }

    private void loadDelegations(int gouvernoratId) {
        repository.getDelegations(gouvernoratId, new ResultCallback<List<Delegation>>() {
            @Override
            public void onSuccess(List<Delegation> data) {
                delegationList.clear();
                delegationList.addAll(data);
                ArrayAdapter<Delegation> adapter = new ArrayAdapter<>(AuthActivity.this, android.R.layout.simple_dropdown_item_1line, delegationList);
                binding.actvOrgDelegation.setAdapter(adapter);
            }

            @Override
            public void onError(String errorMessage) {}
        });
    }

    private void handleSubmit() {
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
        String password = binding.etPassword.getText() != null ? binding.etPassword.getText().toString().trim() : "";

        if (email.isEmpty() || password.isEmpty()) {
            showError("Veuillez remplir l'email et le mot de passe.");
            return;
        }

        if (isRegisterMode) {
            handleRegister(email, password);
        } else {
            handleLogin(email, password);
        }
    }

    private void handleLogin(String email, String password) {
        setLoading(true);
        repository.login(email, password, new ResultCallback<User>() {
            @Override
            public void onSuccess(User data) {
                setLoading(false);
                finishAuth();
            }

            @Override
            public void onError(String errorMessage) {
                setLoading(false);
                showError(errorMessage);
            }
        });
    }

    private void handleRegister(String email, String password) {
        String fullName = binding.etFullName.getText() != null ? binding.etFullName.getText().toString().trim() : "";
        String phone = binding.etPhone.getText() != null ? binding.etPhone.getText().toString().trim() : "";

        if (fullName.isEmpty() || phone.isEmpty()) {
            showError("Veuillez remplir le nom et le téléphone.");
            return;
        }

        Map<String, Object> params = new HashMap<>();
        params.put("role", selectedRole);
        params.put("nom_complet", fullName);
        params.put("email", email);
        params.put("password", password);
        params.put("telephone", phone);

        if ("organisateur".equals(selectedRole)) {
            String orgName = binding.etOrgName.getText() != null ? binding.etOrgName.getText().toString().trim() : "";
            String orgType = binding.actvOrgType.getText() != null ? binding.actvOrgType.getText().toString().trim() : "";
            String orgEmail = binding.etOrgEmail.getText() != null ? binding.etOrgEmail.getText().toString().trim() : "";
            String orgPhone = binding.etOrgPhone.getText() != null ? binding.etOrgPhone.getText().toString().trim() : "";
            String orgAddress = binding.etOrgAddress.getText() != null ? binding.etOrgAddress.getText().toString().trim() : "";

            if (orgName.isEmpty() || orgType.isEmpty() || orgEmail.isEmpty() || orgPhone.isEmpty() || orgAddress.isEmpty() || selectedGouvernoratId == null) {
                showError("Veuillez remplir tous les champs obligatoires de l'organisation.");
                return;
            }

            params.put("org_nom", orgName);
            params.put("org_type", orgType);
            params.put("org_email", orgEmail);
            params.put("org_telephone", orgPhone);
            params.put("org_adresse", orgAddress);
            params.put("org_gouvernorat_id", selectedGouvernoratId);
            if (selectedDelegationId != null) {
                params.put("org_delegation_id", selectedDelegationId);
            }
        }

        setLoading(true);
        repository.register(params, new ResultCallback<User>() {
            @Override
            public void onSuccess(User data) {
                setLoading(false);
                finishAuth();
            }

            @Override
            public void onError(String errorMessage) {
                setLoading(false);
                showError(errorMessage);
            }
        });
    }

    private void finishAuth() {
        setResult(RESULT_OK);
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void setLoading(boolean loading) {
        binding.pbLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSubmit.setEnabled(!loading);
    }

    private void showError(String msg) {
        Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clear forms on exit as per rule #9
        binding.etEmail.setText("");
        binding.etPassword.setText("");
    }
}
