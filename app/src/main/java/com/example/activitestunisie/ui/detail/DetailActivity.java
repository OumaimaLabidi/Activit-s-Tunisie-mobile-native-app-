package com.example.activitestunisie.ui.detail;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.example.activitestunisie.R;
import com.example.activitestunisie.data.model.Activite;
import com.example.activitestunisie.data.model.Organisation;
import com.example.activitestunisie.data.model.User;
import com.example.activitestunisie.data.repository.AppRepository;
import com.example.activitestunisie.data.repository.ResultCallback;
import com.example.activitestunisie.databinding.ActivityDetailBinding;
import com.example.activitestunisie.ui.auth.AuthActivity;
import com.example.activitestunisie.util.FormatUtils;
import com.example.activitestunisie.util.SessionManager;
import com.google.android.material.snackbar.Snackbar;

public class DetailActivity extends AppCompatActivity {
    private ActivityDetailBinding binding;
    private AppRepository repository;
    private SessionManager sessionManager;

    private int activiteId;
    private Activite activite;
    private CountDownTimer countDownTimer;
    private int selectedNbPlaces = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = AppRepository.getInstance(this);
        sessionManager = SessionManager.getInstance(this);

        activiteId = getIntent().getIntExtra("activite_id", -1);
        if (activiteId == -1) {
            finish();
            return;
        }

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        setupPlacesSelector();
        loadDetails();
    }

    private void loadDetails() {
        repository.getActiviteDetails(activiteId, new ResultCallback<Activite>() {
            @Override
            public void onSuccess(Activite data) {
                if (isFinishing() || isDestroyed()) return;
                activite = data;
                bindData();
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                Snackbar.make(binding.getRoot(), errorMessage, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void bindData() {
        if (activite == null) return;

        binding.collapsingToolbar.setTitle(activite.getTitre());
        binding.tvDetailTitle.setText(activite.getTitre());

        binding.tvDetailCategory.setText(activite.getCategorie() != null ? activite.getCategorie() : "Activité");
        binding.tvDetailFormat.setText(activite.getFormat() != null ? activite.getFormat().replace("_", " ") : "Présentiel");

        String dateStr = FormatUtils.formatDateDisplay(activite.getDateDebut());
        String heureStr = FormatUtils.formatHeureDisplay(activite.getHeureDebut());
        String dureeStr = FormatUtils.formatDuree(activite.getDureeHeures());
        binding.tvDetailDate.setText(String.format("%s à %s (%s)", dateStr, heureStr, dureeStr));

        String lieu = (activite.getGouvernorat() != null ? activite.getGouvernorat() : "") +
                (activite.getDelegation() != null && !activite.getDelegation().isEmpty() ? ", " + activite.getDelegation() : "");
        if (activite.getAdresse() != null && !activite.getAdresse().isEmpty()) {
            lieu += " - " + activite.getAdresse();
        }
        binding.tvDetailLieu.setText(lieu.isEmpty() ? "En ligne" : lieu);

        binding.tvDetailPrix.setText(FormatUtils.formatPrix(activite.getPrix()));

        int placesRestantes = activite.getCapacite() - activite.getPlacesReservees();
        binding.tvDetailCapacity.setText(getString(R.string.places_count, Math.max(0, placesRestantes), activite.getCapacite()));
        if (activite.getCapacite() > 0) {
            int progress = (int) Math.round((activite.getPlacesReservees() * 100.0) / activite.getCapacite());
            binding.pbDetailCapacity.setProgress(Math.min(100, progress));
        }

        // Image
        if (activite.getImage() != null && !activite.getImage().trim().isEmpty()) {
            Glide.with(this)
                    .load(activite.getImage())
                    .placeholder(R.drawable.bg_placeholder_gradient)
                    .into(binding.ivDetailHeader);
        }

        // Organisateur
        Organisation org = activite.getOrganisation();
        if (org != null) {
            binding.tvDetailOrgName.setText(org.getNom());
            binding.tvDetailOrgDesc.setText(org.getPresentation() != null ? org.getPresentation() : "");
        } else {
            binding.tvDetailOrgName.setText(activite.getOrganisateur() != null ? activite.getOrganisateur() : "Organisateur");
        }

        // Description
        binding.tvDetailDescription.setText(activite.getDescription() != null ? activite.getDescription() : "");

        // Favorite Button
        binding.btnDetailFav.setImageResource(activite.isFavori() ? R.drawable.ic_favorite_filled : R.drawable.ic_favorite_border);
        binding.btnDetailFav.setOnClickListener(v -> toggleFavorite());

        // CountDown Timer
        startCountdownTimer();

        // Intents
        setupIntents();

        // Bottom Action Button
        updateActionButtonState();
    }

    private void startCountdownTimer() {
        if (countDownTimer != null) countDownTimer.cancel();

        long startTimestamp = FormatUtils.getStartTimestamp(activite.getDateDebut(), activite.getHeureDebut());
        long now = System.currentTimeMillis();
        long diff = startTimestamp - now;

        if (diff <= 0) {
            binding.tvCountdown.setText(R.string.started);
            return;
        }

        countDownTimer = new CountDownTimer(diff, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                binding.tvCountdown.setText(FormatUtils.formatCountdown(millisUntilFinished));
            }

            @Override
            public void onFinish() {
                binding.tvCountdown.setText(R.string.started);
            }
        }.start();
    }

    private void setupPlacesSelector() {
        binding.btnMinusPlace.setOnClickListener(v -> {
            if (selectedNbPlaces > 1) {
                selectedNbPlaces--;
                binding.tvPlacesCount.setText(String.valueOf(selectedNbPlaces));
            }
        });

        binding.btnPlusPlace.setOnClickListener(v -> {
            int remaining = activite != null ? activite.getCapacite() - activite.getPlacesReservees() : 10;
            if (selectedNbPlaces < remaining) {
                selectedNbPlaces++;
                binding.tvPlacesCount.setText(String.valueOf(selectedNbPlaces));
            }
        });
    }

    private void updateActionButtonState() {
        User user = sessionManager.getUser();

        // Cache le bouton S'inscrire et le sélecteur de places pour organisateur ou admin
        if (user != null && (user.isOrganisateur() || user.isAdmin())) {
            binding.layoutPlacesSelector.setVisibility(View.GONE);
            binding.btnActionReserve.setVisibility(View.GONE);
            return;
        }

        String st = activite.getStatutAffiche() != null ? activite.getStatutAffiche() : activite.getStatut();
        if ("terminee".equalsIgnoreCase(st) || "annulee".equalsIgnoreCase(st) || "brouillon".equalsIgnoreCase(st)) {
            binding.layoutPlacesSelector.setVisibility(View.GONE);
            binding.btnActionReserve.setVisibility(View.GONE);
            return;
        }

        binding.btnActionReserve.setVisibility(View.VISIBLE);

        if (!sessionManager.isLoggedIn()) {
            binding.layoutPlacesSelector.setVisibility(View.VISIBLE);
            binding.btnActionReserve.setText(R.string.btn_reserve);
            binding.btnActionReserve.setOnClickListener(v -> {
                startActivity(new Intent(this, AuthActivity.class));
            });
            return;
        }

        if (activite.getMaReservation() != null) {
            binding.layoutPlacesSelector.setVisibility(View.GONE);
            binding.btnActionReserve.setText(R.string.btn_cancel_reservation);
            binding.btnActionReserve.setBackgroundColor(getColor(R.color.status_annulee));
            binding.btnActionReserve.setOnClickListener(v -> confirmCancelReservation());
        } else {
            int remaining = activite.getCapacite() - activite.getPlacesReservees();
            if (remaining <= 0) {
                binding.layoutPlacesSelector.setVisibility(View.GONE);
                binding.btnActionReserve.setText("Complet");
                binding.btnActionReserve.setEnabled(false);
            } else {
                binding.layoutPlacesSelector.setVisibility(View.VISIBLE);
                binding.btnActionReserve.setEnabled(true);
                binding.btnActionReserve.setText(R.string.btn_reserve);
                binding.btnActionReserve.setOnClickListener(v -> confirmReservation());
            }
        }
    }

    private void confirmReservation() {
        new AlertDialog.Builder(this)
                .setTitle("Confirmer la réservation")
                .setMessage(String.format("Voulez-vous réserver %d place(s) pour « %s » ?", selectedNbPlaces, activite.getTitre()))
                .setPositiveButton("Oui", (dialog, which) -> executeReservation())
                .setNegativeButton("Non", null)
                .show();
    }

    private void executeReservation() {
        repository.reserve(activite.getId(), selectedNbPlaces, new ResultCallback<Integer>() {
            @Override
            public void onSuccess(Integer remaining) {
                if (isFinishing() || isDestroyed()) return;
                Snackbar.make(binding.getRoot(), "Réservation effectuée avec succès !", Snackbar.LENGTH_LONG).show();
                loadDetails();
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                Snackbar.make(binding.getRoot(), errorMessage, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void confirmCancelReservation() {
        new AlertDialog.Builder(this)
                .setTitle("Annuler la réservation")
                .setMessage("Êtes-vous sûr de vouloir annuler votre réservation ?")
                .setPositiveButton("Oui", (dialog, which) -> executeCancelReservation())
                .setNegativeButton("Non", null)
                .show();
    }

    private void executeCancelReservation() {
        if (activite.getMaReservation() == null) return;
        repository.cancelReservation(activite.getMaReservation().getId(), new ResultCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean data) {
                if (isFinishing() || isDestroyed()) return;
                Snackbar.make(binding.getRoot(), "Réservation annulée.", Snackbar.LENGTH_LONG).show();
                loadDetails();
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                Snackbar.make(binding.getRoot(), errorMessage, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void toggleFavorite() {
        if (!sessionManager.isLoggedIn()) {
            startActivity(new Intent(this, AuthActivity.class));
            return;
        }
        repository.toggleFavorite(activite.getId(), new ResultCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean isFav) {
                if (isFinishing() || isDestroyed()) return;
                activite.setFavori(isFav);
                binding.btnDetailFav.setImageResource(isFav ? R.drawable.ic_favorite_filled : R.drawable.ic_favorite_border);
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                Snackbar.make(binding.getRoot(), errorMessage, Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    private void setupIntents() {
        Organisation org = activite.getOrganisation();
        String phone = org != null ? org.getTelephonePro() : null;
        String email = org != null ? org.getEmailPro() : null;

        // Call Intent
        binding.btnIntentCall.setOnClickListener(v -> {
            if (phone != null && !phone.isEmpty()) {
                Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone));
                startActivity(intent);
            } else {
                Snackbar.make(binding.getRoot(), "Numéro non disponible", Snackbar.LENGTH_SHORT).show();
            }
        });

        // Email Intent
        binding.btnIntentEmail.setOnClickListener(v -> {
            if (email != null && !email.isEmpty()) {
                Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + email));
                intent.putExtra(Intent.EXTRA_SUBJECT, "Question à propos de " + activite.getTitre());
                startActivity(intent);
            } else {
                Snackbar.make(binding.getRoot(), "Email non disponible", Snackbar.LENGTH_SHORT).show();
            }
        });

        // Directions Intent (Google Maps)
        binding.btnIntentDirections.setOnClickListener(v -> {
            String locationUri;
            if (activite.getLatitude() != null && activite.getLongitude() != null) {
                locationUri = String.format("geo:%f,%f?q=%f,%f(%s)",
                        activite.getLatitude(), activite.getLongitude(),
                        activite.getLatitude(), activite.getLongitude(), Uri.encode(activite.getTitre()));
            } else {
                locationUri = "geo:0,0?q=" + Uri.encode(activite.getAdresse() != null ? activite.getAdresse() : activite.getGouvernorat());
            }
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(locationUri));
            try {
                startActivity(intent);
            } catch (Exception e) {
                Snackbar.make(binding.getRoot(), "Google Maps indisponible.", Snackbar.LENGTH_SHORT).show();
            }
        });

        // Online Link Intent
        if (activite.getLienAcces() != null && !activite.getLienAcces().trim().isEmpty()) {
            binding.btnIntentOnline.setVisibility(View.VISIBLE);
            binding.btnIntentOnline.setOnClickListener(v -> {
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(activite.getLienAcces()));
                startActivity(intent);
            });
        } else {
            binding.btnIntentOnline.setVisibility(View.GONE);
        }

        // Share Intent
        binding.btnIntentShare.setOnClickListener(v -> {
            String shareText = String.format("Découvrez l'activité « %s » sur Activités Tunisie !", activite.getTitre());
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, shareText);
            startActivity(Intent.createChooser(intent, "Partager via"));
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
}
