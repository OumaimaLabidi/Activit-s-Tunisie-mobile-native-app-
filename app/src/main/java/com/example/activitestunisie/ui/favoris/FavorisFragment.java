package com.example.activitestunisie.ui.favoris;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.activitestunisie.data.model.Activite;
import com.example.activitestunisie.data.repository.AppRepository;
import com.example.activitestunisie.data.repository.ResultCallback;
import com.example.activitestunisie.databinding.FragmentFavorisBinding;
import com.example.activitestunisie.ui.auth.AuthActivity;
import com.example.activitestunisie.ui.catalogue.ActiviteAdapter;
import com.example.activitestunisie.ui.detail.DetailActivity;
import com.example.activitestunisie.util.SessionManager;
import com.google.android.material.snackbar.Snackbar;
import java.util.List;

public class FavorisFragment extends Fragment {
    private FragmentFavorisBinding binding;
    private AppRepository repository;
    private SessionManager sessionManager;
    private ActiviteAdapter adapter;

    private boolean isViewAvailable() {
        return isAdded() && binding != null && getView() != null;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentFavorisBinding.inflate(inflater, container, false);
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
        loadFavorites();
    }

    private void setupAdapter() {
        adapter = new ActiviteAdapter(requireContext(), new ActiviteAdapter.OnActiviteClickListener() {
            @Override
            public void onActiviteClick(Activite activite) {
                Intent intent = new Intent(requireContext(), DetailActivity.class);
                intent.putExtra("activite_id", activite.getId());
                startActivity(intent);
            }

            @Override
            public void onFavoriteClick(Activite activite) {
                repository.toggleFavorite(activite.getId(), new ResultCallback<Boolean>() {
                    @Override
                    public void onSuccess(Boolean data) {
                        if (!isViewAvailable()) return;
                        loadFavorites();
                    }

                    @Override
                    public void onError(String errorMessage) {
                        if (!isViewAvailable()) return;
                        Snackbar.make(binding.getRoot(), errorMessage, Snackbar.LENGTH_SHORT).show();
                    }
                });
            }
        });

        binding.rvFavoris.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvFavoris.setAdapter(adapter);
    }

    private void setupSwipeRefresh() {
        binding.swipeRefresh.setOnRefreshListener(this::loadFavorites);
    }

    private void loadFavorites() {
        if (!isViewAvailable()) return;
        binding.pbLoading.setVisibility(View.VISIBLE);
        binding.layoutEmpty.setVisibility(View.GONE);

        repository.getFavorites(new ResultCallback<List<Activite>>() {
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

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
