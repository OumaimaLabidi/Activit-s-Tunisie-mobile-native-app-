package com.example.activitestunisie.ui.reservations;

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
import com.example.activitestunisie.data.model.Reservation;
import com.example.activitestunisie.data.repository.AppRepository;
import com.example.activitestunisie.data.repository.ResultCallback;
import com.example.activitestunisie.databinding.FragmentReservationsBinding;
import com.example.activitestunisie.ui.auth.AuthActivity;
import com.example.activitestunisie.ui.detail.DetailActivity;
import com.example.activitestunisie.util.FormatUtils;
import com.example.activitestunisie.util.SessionManager;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;
import java.util.ArrayList;
import java.util.List;

public class ReservationsFragment extends Fragment {
    private FragmentReservationsBinding binding;
    private AppRepository repository;
    private SessionManager sessionManager;
    private ReservationAdapter adapter;

    private final List<Reservation> allReservations = new ArrayList<>();
    private int selectedTab = 0; // 0=Toutes, 1=À venir, 2=Passées, 3=Annulées

    private boolean isViewAvailable() {
        return isAdded() && binding != null && getView() != null;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentReservationsBinding.inflate(inflater, container, false);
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

        setupTabs();
        setupAdapter();
        setupSwipeRefresh();
        loadReservations();
    }

    private void setupTabs() {
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Toutes"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("À venir"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Passées"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Annulées"));

        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                selectedTab = tab.getPosition();
                filterAndSetData();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void setupAdapter() {
        adapter = new ReservationAdapter(requireContext(), new ReservationAdapter.OnReservationClickListener() {
            @Override
            public void onItemClick(Reservation reservation) {
                Intent intent = new Intent(requireContext(), DetailActivity.class);
                intent.putExtra("activite_id", reservation.getActiviteId());
                startActivity(intent);
            }

            @Override
            public void onCancelClick(Reservation reservation) {
                confirmCancelReservation(reservation);
            }
        });

        binding.rvReservations.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvReservations.setAdapter(adapter);
    }

    private void setupSwipeRefresh() {
        binding.swipeRefresh.setOnRefreshListener(this::loadReservations);
    }

    private void loadReservations() {
        if (!isViewAvailable()) return;
        binding.pbLoading.setVisibility(View.VISIBLE);
        binding.layoutEmpty.setVisibility(View.GONE);

        repository.getMyReservations(new ResultCallback<List<Reservation>>() {
            @Override
            public void onSuccess(List<Reservation> data) {
                if (!isViewAvailable()) return;
                binding.pbLoading.setVisibility(View.GONE);
                binding.swipeRefresh.setRefreshing(false);

                allReservations.clear();
                allReservations.addAll(data);
                filterAndSetData();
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

    private void filterAndSetData() {
        if (!isViewAvailable()) return;
        List<Reservation> filtered = new ArrayList<>();
        long now = System.currentTimeMillis();

        for (Reservation r : allReservations) {
            boolean isConfirmee = "confirmee".equalsIgnoreCase(r.getStatut());
            long start = FormatUtils.getStartTimestamp(r.getDateDebut(), r.getHeureDebut());

            if (selectedTab == 0) {
                filtered.add(r);
            } else if (selectedTab == 1 && isConfirmee && start >= now) {
                filtered.add(r);
            } else if (selectedTab == 2 && isConfirmee && start < now) {
                filtered.add(r);
            } else if (selectedTab == 3 && !isConfirmee) {
                filtered.add(r);
            }
        }

        adapter.setReservations(filtered);
        binding.layoutEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void confirmCancelReservation(Reservation reservation) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Annuler la réservation")
                .setMessage("Êtes-vous sûr de vouloir annuler votre réservation pour « " + reservation.getTitre() + " » ?")
                .setPositiveButton("Oui, annuler", (dialog, which) -> {
                    repository.cancelReservation(reservation.getId(), new ResultCallback<Boolean>() {
                        @Override
                        public void onSuccess(Boolean data) {
                            if (!isViewAvailable()) return;
                            Snackbar.make(binding.getRoot(), "Réservation annulée.", Snackbar.LENGTH_SHORT).show();
                            loadReservations();
                        }

                        @Override
                        public void onError(String errorMessage) {
                            if (!isViewAvailable()) return;
                            Snackbar.make(binding.getRoot(), errorMessage, Snackbar.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton("Non", null)
                .show();
    }

    private final android.os.Handler timerHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            if (isViewAvailable() && adapter != null) {
                adapter.notifyDataSetChanged();
                timerHandler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    public void onResume() {
        super.onResume();
        timerHandler.post(timerRunnable);
    }

    @Override
    public void onPause() {
        super.onPause();
        timerHandler.removeCallbacks(timerRunnable);
    }

    @Override
    public void onDestroyView() {
        timerHandler.removeCallbacks(timerRunnable);
        binding = null;
        super.onDestroyView();
    }
}
