package com.example.activitestunisie.ui.organisateur;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.activitestunisie.data.model.Activite;
import com.example.activitestunisie.data.repository.AppRepository;
import com.example.activitestunisie.data.repository.ResultCallback;
import com.example.activitestunisie.databinding.FragmentOrgActivitesBinding;
import com.example.activitestunisie.ui.auth.AuthActivity;
import com.example.activitestunisie.util.SessionManager;
import com.google.android.material.snackbar.Snackbar;
import java.util.List;

public class OrgActivitesFragment extends Fragment {
    private FragmentOrgActivitesBinding binding;
    private AppRepository repository;
    private SessionManager sessionManager;
    private OrgActiviteAdapter adapter;

    private boolean isViewAvailable() {
        return isAdded() && binding != null && getView() != null;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentOrgActivitesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = AppRepository.getInstance(requireContext());
        sessionManager = SessionManager.getInstance(requireContext());

        if (!sessionManager.isLoggedIn()) {
            startActivity(new Intent(requireContext(), AuthActivity.class));
            return;
        }

        setupAdapter();
        setupSwipeRefresh();

        binding.fabAddActivity.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), OrgSaveActiviteActivity.class);
            startActivity(intent);
        });

        loadOrgActivites();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadOrgActivites();
    }

    private void setupAdapter() {
        adapter = new OrgActiviteAdapter(requireContext(), new OrgActiviteAdapter.OnOrgActiviteActionListener() {
            @Override
            public void onEditClick(Activite activite) {
                Intent intent = new Intent(requireContext(), OrgSaveActiviteActivity.class);
                intent.putExtra("activite_id", activite.getId());
                startActivity(intent);
            }

            @Override
            public void onParticipantsClick(Activite activite) {
                Intent intent = new Intent(requireContext(), OrgParticipantsActivity.class);
                intent.putExtra("activite_id", activite.getId());
                startActivity(intent);
            }

            @Override
            public void onSetStatutClick(Activite activite, String statutAction) {
                confirmSetStatut(activite, statutAction);
            }
        });

        binding.rvOrgActivites.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvOrgActivites.setAdapter(adapter);
    }

    private void setupSwipeRefresh() {
        binding.swipeRefresh.setOnRefreshListener(this::loadOrgActivites);
    }

    private void loadOrgActivites() {
        if (!isViewAvailable()) return;
        binding.pbLoading.setVisibility(View.VISIBLE);
        binding.layoutEmpty.setVisibility(View.GONE);

        repository.getOrgActivites(new ResultCallback<List<Activite>>() {
            @Override
            public void onSuccess(List<Activite> data) {
                if (!isViewAvailable()) return;
                binding.pbLoading.setVisibility(View.GONE);
                binding.swipeRefresh.setRefreshing(false);
                adapter.setActivites(data);

                if (data.isEmpty()) {
                    binding.layoutEmpty.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String errorMessage) {
                if (!isViewAvailable()) return;
                binding.pbLoading.setVisibility(View.GONE);
                binding.swipeRefresh.setRefreshing(false);
                Snackbar.make(binding.getRoot(), errorMessage, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void confirmSetStatut(Activite activite, String statutAction) {
        String msg = "Voulez-vous vraiment passer cette activité en « " + statutAction + " » ?";
        if ("annuler".equals(statutAction)) {
            msg = "Êtes-vous sûr de vouloir annuler « " + activite.getTitre() + " » ? Tous les participants recevront une notification.";
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Changement de statut")
                .setMessage(msg)
                .setPositiveButton("Confirmer", (dialog, which) -> {
                    repository.setOrgStatut(activite.getId(), statutAction, new ResultCallback<Boolean>() {
                        @Override
                        public void onSuccess(Boolean data) {
                            if (!isViewAvailable()) return;
                            Snackbar.make(binding.getRoot(), "Statut mis à jour avec succès !", Snackbar.LENGTH_SHORT).show();
                            loadOrgActivites();
                        }

                        @Override
                        public void onError(String errorMessage) {
                            if (!isViewAvailable()) return;
                            Snackbar.make(binding.getRoot(), errorMessage, Snackbar.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
