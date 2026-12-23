package com.example.activitestunisie.ui.organisateur;

import android.Manifest;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import com.bumptech.glide.Glide;
import com.example.activitestunisie.R;
import com.example.activitestunisie.data.model.Activite;
import com.example.activitestunisie.data.model.Category;
import com.example.activitestunisie.data.model.Organisation;
import com.example.activitestunisie.data.repository.AppRepository;
import com.example.activitestunisie.data.repository.ResultCallback;
import com.example.activitestunisie.databinding.ActivityOrgSaveBinding;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class OrgSaveActiviteActivity extends AppCompatActivity {
    private ActivityOrgSaveBinding binding;
    private AppRepository repository;

    private int activiteId = 0;
    private final List<Category> categoryList = new ArrayList<>();
    private Integer selectedCategoryId = null;
    private String selectedFormat = "presentiel";
    private Organisation myOrg = null;

    private Uri cameraTempUri = null;
    private String selectedImageUri = null;

    private final ActivityResultLauncher<String> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && !isFinishing() && !isDestroyed()) {
                    String savedPath = copyUriToInternalStorage(uri);
                    if (savedPath != null) {
                        selectedImageUri = savedPath;
                        binding.etImageUrl.setText(selectedImageUri);
                        Glide.with(this).load(selectedImageUri).into(binding.ivImagePreview);
                    }
                }
            });

    private final ActivityResultLauncher<Uri> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success && cameraTempUri != null && !isFinishing() && !isDestroyed()) {
                    selectedImageUri = cameraTempUri.toString();
                    binding.etImageUrl.setText(selectedImageUri);
                    Glide.with(this).load(selectedImageUri).into(binding.ivImagePreview);
                }
            });

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    launchCamera();
                } else {
                    Snackbar.make(binding.getRoot(), "Permission caméra refusée.", Snackbar.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOrgSaveBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = AppRepository.getInstance(this);
        activiteId = getIntent().getIntExtra("activite_id", 0);

        if (activiteId > 0) {
            binding.tvFormTitle.setText(R.string.title_edit_activity);
        }

        binding.tilGouvernorat.setVisibility(View.GONE);
        binding.tilDelegation.setVisibility(View.GONE);
        binding.tilAdresse.setVisibility(View.GONE);

        setupDateAndTimePickers();
        setupFormatDropdown();
        setupImagePickers();
        loadMyOrganisation();
        loadCategories();

        binding.btnSaveDraft.setOnClickListener(v -> saveActivite(false));
        binding.btnPublish.setOnClickListener(v -> saveActivite(true));
    }

    private void setupImagePickers() {
        binding.btnPickGallery.setOnClickListener(v -> galleryLauncher.launch("image/*"));
        binding.btnTakePhoto.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchCamera();
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
            }
        });
    }

    private void launchCamera() {
        try {
            File photoFile = new File(getCacheDir(), "camera_act_" + System.currentTimeMillis() + ".jpg");
            cameraTempUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", photoFile);
            cameraLauncher.launch(cameraTempUri);
        } catch (Exception e) {
            Snackbar.make(binding.getRoot(), "Impossible de lancer la caméra.", Snackbar.LENGTH_SHORT).show();
        }
    }

    private String copyUriToInternalStorage(Uri uri) {
        try {
            InputStream in = getContentResolver().openInputStream(uri);
            File dest = new File(getFilesDir(), "img_act_" + System.currentTimeMillis() + ".jpg");
            OutputStream out = new FileOutputStream(dest);
            byte[] buf = new byte[1024];
            int len;
            if (in != null) {
                while ((len = in.read(buf)) > 0) {
                    out.write(buf, 0, len);
                }
                in.close();
            }
            out.close();
            return Uri.fromFile(dest).toString();
        } catch (Exception e) {
            return uri.toString();
        }
    }

    private void setupDateAndTimePickers() {
        binding.etDateDebut.setOnClickListener(v -> showDatePicker(true));
        binding.etDateFin.setOnClickListener(v -> showDatePicker(false));
        binding.etHeureDebut.setOnClickListener(v -> showTimePicker());
    }

    private void showDatePicker(boolean isStart) {
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker().build();
        picker.addOnPositiveButtonClickListener(selection -> {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            String formatted = sdf.format(new Date(selection));
            if (isStart) {
                binding.etDateDebut.setText(formatted);
                if (binding.etDateFin.getText() == null || binding.etDateFin.getText().toString().isEmpty()) {
                    binding.etDateFin.setText(formatted);
                }
            } else {
                binding.etDateFin.setText(formatted);
            }
        });
        picker.show(getSupportFragmentManager(), "DatePicker");
    }

    private void showTimePicker() {
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(9)
                .setMinute(0)
                .build();
        picker.addOnPositiveButtonClickListener(v -> {
            String time = String.format(Locale.getDefault(), "%02d:%02d:00", picker.getHour(), picker.getMinute());
            binding.etHeureDebut.setText(time);
        });
        picker.show(getSupportFragmentManager(), "TimePicker");
    }

    private void setupFormatDropdown() {
        String[] formats = new String[]{"presentiel", "en_ligne", "hybride"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, formats);
        binding.actvFormat.setAdapter(adapter);
        binding.actvFormat.setText("presentiel", false);

        binding.actvFormat.setOnItemClickListener((parent, view, position, id) -> {
            selectedFormat = formats[position];
            updateFormatFields();
        });
        updateFormatFields();
    }

    private void updateFormatFields() {
        if ("en_ligne".equals(selectedFormat)) {
            binding.tilLienAcces.setVisibility(View.VISIBLE);
            binding.tvOrgLieuInfo.setVisibility(View.GONE);
        } else if ("hybride".equals(selectedFormat)) {
            binding.tilLienAcces.setVisibility(View.VISIBLE);
            if (myOrg != null) binding.tvOrgLieuInfo.setVisibility(View.VISIBLE);
        } else {
            binding.tilLienAcces.setVisibility(View.GONE);
            if (myOrg != null) binding.tvOrgLieuInfo.setVisibility(View.VISIBLE);
        }
    }

    private void loadMyOrganisation() {
        repository.getMyOrganisation(new ResultCallback<Organisation>() {
            @Override
            public void onSuccess(Organisation org) {
                if (isFinishing() || isDestroyed()) return;
                myOrg = org;
                String locationText = "Lieu : adresse de votre organisation : " +
                        (org.getAdresse() != null ? org.getAdresse() : "") +
                        (org.getDelegation() != null ? ", " + org.getDelegation() : "") +
                        (org.getGouvernorat() != null ? " (" + org.getGouvernorat() + ")" : "");
                binding.tvOrgLieuInfo.setText(locationText);
                updateFormatFields();
            }

            @Override
            public void onError(String errorMessage) {}
        });
    }

    private void loadCategories() {
        repository.getCategories(new ResultCallback<List<Category>>() {
            @Override
            public void onSuccess(List<Category> data) {
                if (isFinishing() || isDestroyed()) return;
                categoryList.clear();
                categoryList.addAll(data);
                ArrayAdapter<Category> adapter = new ArrayAdapter<>(OrgSaveActiviteActivity.this, android.R.layout.simple_dropdown_item_1line, categoryList);
                binding.actvCategorie.setAdapter(adapter);

                if (activiteId > 0) {
                    loadExistingActivityDetails();
                }
            }

            @Override
            public void onError(String errorMessage) {}
        });

        binding.actvCategorie.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < categoryList.size()) {
                selectedCategoryId = categoryList.get(position).getId();
            }
        });
    }

    private void loadExistingActivityDetails() {
        repository.getActiviteDetails(activiteId, new ResultCallback<Activite>() {
            @Override
            public void onSuccess(Activite a) {
                if (isFinishing() || isDestroyed()) return;
                binding.etTitre.setText(a.getTitre());
                binding.etDescription.setText(a.getDescription());
                binding.etDateDebut.setText(a.getDateDebut());
                binding.etDateFin.setText(a.getDateFin());
                binding.etHeureDebut.setText(a.getHeureDebut());
                binding.etDuree.setText(String.valueOf(a.getDureeHeures()));
                binding.etPrix.setText(String.valueOf(a.getPrix()));
                binding.etCapacite.setText(String.valueOf(a.getCapacite()));
                binding.etModalitePaiement.setText(a.getModalitePaiement() != null ? a.getModalitePaiement() : "");
                binding.etLienAcces.setText(a.getLienAcces() != null ? a.getLienAcces() : "");

                if (a.getImage() != null && !a.getImage().isEmpty()) {
                    selectedImageUri = a.getImage();
                    binding.etImageUrl.setText(selectedImageUri);
                    Glide.with(OrgSaveActiviteActivity.this).load(selectedImageUri).into(binding.ivImagePreview);
                }

                selectedCategoryId = a.getCategorieId();
                if (a.getCategorie() != null) {
                    binding.actvCategorie.setText(a.getCategorie(), false);
                }

                selectedFormat = a.getFormat() != null ? a.getFormat() : "presentiel";
                binding.actvFormat.setText(selectedFormat, false);
                updateFormatFields();
            }

            @Override
            public void onError(String errorMessage) {}
        });
    }

    private void saveActivite(boolean publier) {
        String titre = binding.etTitre.getText() != null ? binding.etTitre.getText().toString().trim() : "";
        String desc = binding.etDescription.getText() != null ? binding.etDescription.getText().toString().trim() : "";
        String dateDebut = binding.etDateDebut.getText() != null ? binding.etDateDebut.getText().toString().trim() : "";
        String dateFin = binding.etDateFin.getText() != null ? binding.etDateFin.getText().toString().trim() : "";
        String heureDebut = binding.etHeureDebut.getText() != null ? binding.etHeureDebut.getText().toString().trim() : "";
        String dureeStr = binding.etDuree.getText() != null ? binding.etDuree.getText().toString().trim() : "";
        String prixStr = binding.etPrix.getText() != null ? binding.etPrix.getText().toString().trim() : "";
        String capaciteStr = binding.etCapacite.getText() != null ? binding.etCapacite.getText().toString().trim() : "";
        String modalite = binding.etModalitePaiement.getText() != null ? binding.etModalitePaiement.getText().toString().trim() : "";
        String lienAcces = binding.etLienAcces.getText() != null ? binding.etLienAcces.getText().toString().trim() : "";
        String image = binding.etImageUrl.getText() != null ? binding.etImageUrl.getText().toString().trim() : "";

        if (titre.isEmpty()) {
            showError("Le titre est obligatoire.");
            return;
        }

        if (publier) {
            if (dateDebut.isEmpty() || dateFin.isEmpty()) {
                showError("Les dates de début et de fin sont obligatoires pour publier.");
                return;
            }
            if (dateFin.compareTo(dateDebut) < 0) {
                showError("La date de fin ne peut pas précéder la date de début.");
                return;
            }
        }

        double dureeVal = 1.0;
        if (!dureeStr.isEmpty()) {
            try {
                dureeVal = Double.parseDouble(dureeStr.replace(',', '.'));
            } catch (Exception ignored) {}
        }

        double prixVal = 0.0;
        if (!prixStr.isEmpty()) {
            try {
                prixVal = Double.parseDouble(prixStr.replace(',', '.'));
            } catch (Exception ignored) {}
        }

        int capaciteVal = 10;
        if (!capaciteStr.isEmpty()) {
            try {
                capaciteVal = Integer.parseInt(capaciteStr);
            } catch (Exception ignored) {}
        }

        Map<String, Object> params = new HashMap<>();
        if (activiteId > 0) params.put("id", activiteId);
        params.put("titre", titre);
        params.put("description", desc);
        params.put("categorie_id", selectedCategoryId != null ? selectedCategoryId : 1);
        params.put("format", selectedFormat);
        params.put("lien_acces", lienAcces);
        params.put("date_debut", dateDebut);
        params.put("date_fin", dateFin);
        params.put("heure_debut", heureDebut);
        params.put("duree_heures", dureeVal);
        params.put("prix", prixVal);
        params.put("capacite", capaciteVal);
        params.put("modalite_paiement", modalite);
        if (selectedImageUri != null && !selectedImageUri.isEmpty()) {
            params.put("image", selectedImageUri);
        } else if (!image.isEmpty()) {
            params.put("image", image);
        }
        params.put("publier", publier);

        setLoading(true);
        repository.saveOrgActivite(params, new ResultCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean data) {
                if (isFinishing() || isDestroyed()) return;
                setLoading(false);
                Snackbar.make(binding.getRoot(), "Activité enregistrée avec succès !", Snackbar.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                setLoading(false);
                showError(errorMessage);
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.pbLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSaveDraft.setEnabled(!loading);
        binding.btnPublish.setEnabled(!loading);
    }

    private void showError(String msg) {
        Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_LONG).show();
    }
}
