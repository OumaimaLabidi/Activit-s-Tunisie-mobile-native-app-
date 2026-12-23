
package com.example.activitestunisie.ui.catalogue;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SearchView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.activitestunisie.R;
import com.example.activitestunisie.data.model.Activite;
import com.example.activitestunisie.data.model.Category;
import com.example.activitestunisie.data.repository.AppRepository;
import com.example.activitestunisie.data.repository.ResultCallback;
import com.example.activitestunisie.databinding.FragmentCatalogueBinding;
import com.example.activitestunisie.ui.auth.AuthActivity;
import com.example.activitestunisie.ui.detail.DetailActivity;
import com.example.activitestunisie.util.SessionManager;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;
import java.util.Map;

public class CatalogueFragment extends Fragment {

    private FragmentCatalogueBinding binding;

    private AppRepository repository;
    private SessionManager sessionManager;

    private ActiviteAdapter activiteAdapter;
    private CategoryChipAdapter categoryChipAdapter;

    private FusedLocationProviderClient locationClient;

    private Double userLat = null;
    private Double userLng = null;

    private String currentQuery = null;
    private Integer currentCategoryId = null;

    private FilterBottomSheetFragment.FilterState currentFilterState =
            new FilterBottomSheetFragment.FilterState();

    // Permission GPS : fonctionnement original conservé.
    private final ActivityResultLauncher<String> locationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    isGranted -> {
                        if (isGranted) {
                            fetchLocationAndReload();
                        }
                    }
            );

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentCatalogueBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        repository = AppRepository.getInstance(requireContext());
        sessionManager = SessionManager.getInstance(requireContext());

        locationClient =
                LocationServices.getFusedLocationProviderClient(requireContext());

        setupAdapters();
        setupSearchView();
        setupSwipeRefresh();
        setupFilterButton();

        // GPS : mêmes appels et même fonctionnement que dans le fichier original.
        checkLocationPermission();

        loadCategories();
        loadCatalogue();
    }

    /**
     * Vérifie que le Fragment est toujours attaché
     * et que sa vue existe avant toute manipulation de binding.
     */
    private boolean isViewAvailable() {
        return isAdded()
                && binding != null
                && getView() != null;
    }

    private void setupAdapters() {

        activiteAdapter = new ActiviteAdapter(
                requireContext(),
                new ActiviteAdapter.OnActiviteClickListener() {

                    @Override
                    public void onActiviteClick(Activite activite) {

                        if (!isViewAvailable()) {
                            return;
                        }

                        Intent intent = new Intent(
                                requireContext(),
                                DetailActivity.class
                        );

                        intent.putExtra("activite_id", activite.getId());
                        startActivity(intent);
                    }

                    @Override
                    public void onFavoriteClick(Activite activite) {

                        if (!isViewAvailable()) {
                            return;
                        }

                        if (!sessionManager.isLoggedIn()) {

                            Snackbar.make(
                                    binding.getRoot(),
                                    "Connexion requise pour ajouter aux favoris",
                                    Snackbar.LENGTH_LONG
                            ).setAction("Se connecter", v -> {

                                if (isViewAvailable()) {
                                    startActivity(
                                            new Intent(
                                                    requireContext(),
                                                    AuthActivity.class
                                            )
                                    );
                                }

                            }).show();

                            return;
                        }

                        repository.toggleFavorite(
                                activite.getId(),
                                new ResultCallback<Boolean>() {

                                    @Override
                                    public void onSuccess(Boolean isFav) {

                                        if (!isViewAvailable()) {
                                            return;
                                        }

                                        activite.setFavori(isFav);

                                        activiteAdapter.notifyDataSetChanged();

                                        String msg = isFav
                                                ? "Ajouté aux favoris"
                                                : "Retiré des favoris";

                                        Snackbar.make(
                                                binding.getRoot(),
                                                msg,
                                                Snackbar.LENGTH_SHORT
                                        ).show();
                                    }

                                    @Override
                                    public void onError(String errorMessage) {

                                        if (!isViewAvailable()) {
                                            return;
                                        }

                                        Snackbar.make(
                                                binding.getRoot(),
                                                errorMessage,
                                                Snackbar.LENGTH_SHORT
                                        ).show();
                                    }
                                }
                        );
                    }
                }
        );

        binding.rvCatalogue.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        binding.rvCatalogue.setAdapter(activiteAdapter);

        categoryChipAdapter = new CategoryChipAdapter(
                requireContext(),
                categoryId -> {

                    if (!isViewAvailable()) {
                        return;
                    }

                    currentCategoryId = categoryId;
                    loadCatalogue();
                }
        );

        binding.rvCategoryChips.setAdapter(categoryChipAdapter);
    }

    private void setupSearchView() {

        binding.searchView.setOnQueryTextListener(
                new SearchView.OnQueryTextListener() {

                    @Override
                    public boolean onQueryTextSubmit(String query) {

                        if (!isViewAvailable()) {
                            return true;
                        }

                        currentQuery = query;
                        loadCatalogue();

                        return true;
                    }

                    @Override
                    public boolean onQueryTextChange(String newText) {

                        if (!isViewAvailable()) {
                            return false;
                        }

                        if (newText.isEmpty() && currentQuery != null) {

                            currentQuery = null;
                            loadCatalogue();
                        }

                        return false;
                    }
                }
        );
    }

    private void setupSwipeRefresh() {

        binding.swipeRefresh.setOnRefreshListener(
                this::loadCatalogue
        );
    }

    private void setupFilterButton() {

        binding.btnFilter.setOnClickListener(v -> {

            if (!isViewAvailable()) {
                return;
            }

            FilterBottomSheetFragment bottomSheet =
                    new FilterBottomSheetFragment();

            bottomSheet.setListener(
                    filterState -> {

                        if (!isViewAvailable()) {
                            return;
                        }

                        currentFilterState = filterState;
                        loadCatalogue();

                    },
                    currentFilterState
            );

            bottomSheet.show(
                    getChildFragmentManager(),
                    "FilterBottomSheet"
            );
        });
    }

    // =========================================================
    // GPS : fonctionnement original conservé sans modification.
    // =========================================================

    private void checkLocationPermission() {

        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED) {

            fetchLocationAndReload();

        } else {

            locationPermissionLauncher.launch(
                    Manifest.permission.ACCESS_FINE_LOCATION
            );
        }
    }

    private void fetchLocationAndReload() {

        if (!isAdded() || locationClient == null) {
            return;
        }

        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED) {

            locationClient.getLastLocation()
                    .addOnSuccessListener(requireActivity(), location -> {

                        if (location != null) {

                            userLat = location.getLatitude();
                            userLng = location.getLongitude();
                        }
                    });
        }
    }

    // =========================================================
    // Chargement des catégories
    // =========================================================

    private void loadCategories() {

        if (!isViewAvailable() || repository == null) {
            return;
        }

        repository.getCategories(
                new ResultCallback<List<Category>>() {

                    @Override
                    public void onSuccess(List<Category> data) {

                        if (!isViewAvailable()
                                || categoryChipAdapter == null) {
                            return;
                        }

                        categoryChipAdapter.setCategories(data);
                    }

                    @Override
                    public void onError(String errorMessage) {
                        // Aucun affichage d'erreur dans le fonctionnement original.
                    }
                }
        );
    }

    // =========================================================
    // Chargement du catalogue
    // =========================================================

    private void loadCatalogue() {

        if (!isViewAvailable() || repository == null) {
            return;
        }

        binding.pbLoading.setVisibility(View.VISIBLE);
        binding.layoutEmpty.setVisibility(View.GONE);
        binding.layoutError.setVisibility(View.GONE);

        Map<String, Object> params =
                currentFilterState.toMap(userLat, userLng);

        if (currentQuery != null
                && !currentQuery.trim().isEmpty()) {

            params.put("q", currentQuery.trim());
        }

        if (currentCategoryId != null) {

            params.put("categorie_id", currentCategoryId);
        }

        repository.getCatalogue(
                params,
                new ResultCallback<List<Activite>>() {

                    @Override
                    public void onSuccess(List<Activite> data) {

                        // Protection contre une réponse après destruction de la vue.
                        if (!isViewAvailable()
                                || activiteAdapter == null) {
                            return;
                        }

                        binding.pbLoading.setVisibility(View.GONE);
                        binding.swipeRefresh.setRefreshing(false);

                        activiteAdapter.setActivites(data);

                        binding.tvResultCount.setText(
                                getString(
                                        R.string.activities_found,
                                        data.size()
                                )
                        );

                        binding.layoutEmpty.setVisibility(
                                data.isEmpty()
                                        ? View.VISIBLE
                                        : View.GONE
                        );

                        String lastSync =
                                sessionManager.getLastSyncTime();

                        if (!"Jamais".equals(lastSync)) {

                            binding.tvOfflineBanner.setVisibility(
                                    View.GONE
                            );
                        }
                    }

                    @Override
                    public void onError(String errorMessage) {

                        if (!isViewAvailable()) {
                            return;
                        }

                        binding.pbLoading.setVisibility(View.GONE);
                        binding.swipeRefresh.setRefreshing(false);

                        binding.layoutError.setVisibility(View.VISIBLE);

                        binding.tvErrorMsg.setText(errorMessage);

                        binding.btnRetry.setOnClickListener(
                                v -> loadCatalogue()
                        );

                        binding.tvOfflineBanner.setVisibility(
                                View.VISIBLE
                        );

                        binding.tvOfflineBanner.setText(
                                getString(
                                        R.string.offline_banner,
                                        sessionManager.getLastSyncTime()
                                )
                        );
                    }
                }
        );
    }

    // =========================================================
    // Nettoyage du binding à la destruction de la vue
    // =========================================================

    @Override
    public void onDestroyView() {

        binding = null;

        super.onDestroyView();
    }
}
