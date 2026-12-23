package com.example.activitestunisie.ui.organisateur;

import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.activitestunisie.data.model.OrgParticipant;
import com.example.activitestunisie.data.repository.AppRepository;
import com.example.activitestunisie.data.repository.ResultCallback;
import com.example.activitestunisie.databinding.ActivityOrgParticipantsBinding;
import com.google.android.material.snackbar.Snackbar;
import java.util.List;

public class OrgParticipantsActivity extends AppCompatActivity {
    private ActivityOrgParticipantsBinding binding;
    private AppRepository repository;
    private OrgParticipantAdapter adapter;
    private int activiteId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOrgParticipantsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = AppRepository.getInstance(this);
        activiteId = getIntent().getIntExtra("activite_id", -1);

        if (activiteId == -1) {
            finish();
            return;
        }

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        setupSwipeRefresh();
        loadParticipants();
    }

    private void setupSwipeRefresh() {
        binding.swipeRefresh.setOnRefreshListener(this::loadParticipants);
    }

    private void loadParticipants() {
        binding.pbLoading.setVisibility(View.VISIBLE);
        binding.layoutEmpty.setVisibility(View.GONE);

        repository.getOrgParticipants(activiteId, new ResultCallback<List<OrgParticipant>>() {
            @Override
            public void onSuccess(List<OrgParticipant> data) {
                if (isFinishing() || isDestroyed()) return;
                binding.pbLoading.setVisibility(View.GONE);
                binding.swipeRefresh.setRefreshing(false);

                binding.tvParticipantsCount.setText("Total participants inscrits : " + data.size());

                adapter = new OrgParticipantAdapter(OrgParticipantsActivity.this, true, (participant, newStatut) -> {
                    repository.updateOrgPaiement(participant.getReservationId(), newStatut, new ResultCallback<Boolean>() {
                        @Override
                        public void onSuccess(Boolean success) {
                            if (isFinishing() || isDestroyed()) return;
                            participant.setStatutPaiement(newStatut);
                            Snackbar.make(binding.getRoot(), "Statut de paiement mis à jour.", Snackbar.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onError(String errorMessage) {
                            if (isFinishing() || isDestroyed()) return;
                            Snackbar.make(binding.getRoot(), errorMessage, Snackbar.LENGTH_LONG).show();
                            loadParticipants(); // Revert UI
                        }
                    });
                });

                binding.rvParticipants.setLayoutManager(new LinearLayoutManager(OrgParticipantsActivity.this));
                binding.rvParticipants.setAdapter(adapter);
                adapter.setParticipants(data);

                if (data.isEmpty()) {
                    binding.layoutEmpty.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                binding.pbLoading.setVisibility(View.GONE);
                binding.swipeRefresh.setRefreshing(false);
                Snackbar.make(binding.getRoot(), errorMessage, Snackbar.LENGTH_LONG).show();
            }
        });
    }
}
