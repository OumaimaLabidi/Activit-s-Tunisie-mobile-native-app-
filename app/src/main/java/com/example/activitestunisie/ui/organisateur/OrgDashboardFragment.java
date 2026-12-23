package com.example.activitestunisie.ui.organisateur;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.activitestunisie.R;
import com.example.activitestunisie.data.model.OrgDashboard;
import com.example.activitestunisie.data.repository.AppRepository;
import com.example.activitestunisie.data.repository.ResultCallback;
import com.example.activitestunisie.databinding.FragmentOrgDashboardBinding;
import com.google.android.material.snackbar.Snackbar;

public class OrgDashboardFragment extends Fragment {
    private FragmentOrgDashboardBinding binding;
    private AppRepository repository;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentOrgDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = AppRepository.getInstance(requireContext());

        binding.btnCreateActivity.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), OrgSaveActiviteActivity.class)));
        // Le chargement se fait dans onResume() (appelé juste après) : un seul chargement.
    }

    @Override
    public void onResume() {
        super.onResume();
        loadDashboardData();
    }

    /** Le fragment peut être remplacé avant l'arrivée de la réponse : on vérifie que la vue existe encore. */
    private boolean isViewAvailable() {
        return isAdded() && binding != null && getView() != null;
    }

    private void loadDashboardData() {
        if (!isViewAvailable() || repository == null) return;

        repository.getOrgDashboard(new ResultCallback<OrgDashboard>() {
            @Override
            public void onSuccess(OrgDashboard data) {
                if (!isViewAvailable() || data == null) return;

                binding.tvStatPublished.setText(String.valueOf(data.getActivitesPubliees()));
                binding.tvStatUpcoming.setText(String.valueOf(data.getAVenir()));
                binding.tvStatFinished.setText(String.valueOf(data.getTerminees()));
                binding.tvStatFull.setText(String.valueOf(data.getCompletes()));

                binding.tvStatInscriptions.setText(getString(R.string.stat_inscriptions) + " : " + data.getInscriptions());
                binding.tvStatReservedPlaces.setText(getString(R.string.stat_reserved_places) + " : " + data.getPlacesReservees());
                binding.tvStatAvailablePlaces.setText(getString(R.string.stat_available_places) + " : " + data.getPlacesDisponibles());

                int totalCapacity = data.getPlacesReservees() + data.getPlacesDisponibles();
                int fillRate = totalCapacity > 0 ? (int) Math.round((data.getPlacesReservees() * 100.0) / totalCapacity) : 0;
                binding.pbDashboardFillRate.setProgress(fillRate);
                binding.tvDashboardFillRatePercent.setText(fillRate + "%");
            }

            @Override
            public void onError(String errorMessage) {
                if (!isViewAvailable()) return;
                Snackbar.make(binding.getRoot(), errorMessage, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}