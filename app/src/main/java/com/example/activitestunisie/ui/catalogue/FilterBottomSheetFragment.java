package com.example.activitestunisie.ui.catalogue;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.example.activitestunisie.R;
import com.example.activitestunisie.data.model.Gouvernorat;
import com.example.activitestunisie.data.repository.AppRepository;
import com.example.activitestunisie.data.repository.ResultCallback;
import com.example.activitestunisie.databinding.DialogFilterBottomSheetBinding;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FilterBottomSheetFragment extends BottomSheetDialogFragment {

    public interface FilterListener {
        void onApplyFilters(FilterState filterState);
    }

    public static class FilterState implements Serializable {
        public String price; // "gratuit", "payant", null
        public String format; // "presentiel", "en_ligne", "hybride", null
        public Integer gouvernoratId;
        public boolean aroundMe;
        public int radiusKm = 10;
        public boolean availableOnly;
        public String tri; // "distance", "prix", null

        public Map<String, Object> toMap(Double userLat, Double userLng) {
            Map<String, Object> map = new HashMap<>();
            if (price != null) map.put("prix", price);
            if (format != null) map.put("format", format);
            if (gouvernoratId != null && gouvernoratId > 0) map.put("gouvernorat_id", gouvernoratId);
            if (availableOnly) map.put("disponible", 1);
            if (aroundMe && userLat != null && userLng != null) {
                map.put("lat", userLat);
                map.put("lng", userLng);
                map.put("rayon_km", radiusKm);
            }
            if (tri != null) map.put("tri", tri);
            return map;
        }
    }

    private DialogFilterBottomSheetBinding binding;
    private FilterListener listener;
    private FilterState currentState = new FilterState();
    private final List<Gouvernorat> gouvernoratList = new ArrayList<>();
    private Integer selectedGouvernoratId = null;

    public void setListener(FilterListener listener, FilterState initial) {
        this.listener = listener;
        if (initial != null) {
            this.currentState = initial;
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DialogFilterBottomSheetBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        loadGouvernorats();
        setupViews();
    }

    private void setupViews() {
        // Price toggle
        if ("gratuit".equals(currentState.price)) binding.toggleGroupPrice.check(R.id.btnPriceFree);
        else if ("payant".equals(currentState.price)) binding.toggleGroupPrice.check(R.id.btnPricePaid);
        else binding.toggleGroupPrice.check(R.id.btnPriceAll);

        // Format toggle
        if ("presentiel".equals(currentState.format)) binding.toggleGroupFormat.check(R.id.btnFormatPresentiel);
        else if ("en_ligne".equals(currentState.format)) binding.toggleGroupFormat.check(R.id.btnFormatEnLigne);
        else if ("hybride".equals(currentState.format)) binding.toggleGroupFormat.check(R.id.btnFormatHybride);
        else binding.toggleGroupFormat.check(R.id.btnFormatAll);

        // Around Me
        binding.switchAroundMe.setChecked(currentState.aroundMe);
        binding.layoutRadiusSlider.setVisibility(currentState.aroundMe ? View.VISIBLE : View.GONE);
        binding.sliderRadius.setValue(currentState.radiusKm);
        binding.tvRadiusLabel.setText("Rayon : " + currentState.radiusKm + " km");

        binding.switchAroundMe.setOnCheckedChangeListener((buttonView, isChecked) -> {
            binding.layoutRadiusSlider.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });

        binding.sliderRadius.addOnChangeListener((slider, value, fromUser) -> {
            int radius = (int) value;
            binding.tvRadiusLabel.setText("Rayon : " + radius + " km");
        });

        // Available Only
        binding.switchAvailableOnly.setChecked(currentState.availableOnly);

        // Sort toggle
        if ("distance".equals(currentState.tri)) binding.toggleGroupSort.check(R.id.btnSortDistance);
        else if ("prix".equals(currentState.tri)) binding.toggleGroupSort.check(R.id.btnSortPrice);
        else binding.toggleGroupSort.check(R.id.btnSortDate);

        // Buttons
        binding.btnApply.setOnClickListener(v -> applyFilters());
        binding.btnReset.setOnClickListener(v -> resetFilters());
    }

    private void loadGouvernorats() {
        AppRepository.getInstance(requireContext()).getGouvernorats(new ResultCallback<List<Gouvernorat>>() {
            @Override
            public void onSuccess(List<Gouvernorat> data) {
                gouvernoratList.clear();
                gouvernoratList.add(new Gouvernorat(0, "Tous les gouvernorats", 0, 0));
                gouvernoratList.addAll(data);
                if (getContext() != null) {
                    ArrayAdapter<Gouvernorat> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, gouvernoratList);
                    binding.actvGouvernoratFilter.setAdapter(adapter);
                }
            }

            @Override
            public void onError(String errorMessage) {}
        });

        binding.actvGouvernoratFilter.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < gouvernoratList.size()) {
                int gId = gouvernoratList.get(position).getId();
                selectedGouvernoratId = gId > 0 ? gId : null;
            }
        });
    }

    private void applyFilters() {
        FilterState state = new FilterState();

        int checkedPrice = binding.toggleGroupPrice.getCheckedButtonId();
        if (checkedPrice == R.id.btnPriceFree) state.price = "gratuit";
        else if (checkedPrice == R.id.btnPricePaid) state.price = "payant";
        else state.price = null;

        int checkedFormat = binding.toggleGroupFormat.getCheckedButtonId();
        if (checkedFormat == R.id.btnFormatPresentiel) state.format = "presentiel";
        else if (checkedFormat == R.id.btnFormatEnLigne) state.format = "en_ligne";
        else if (checkedFormat == R.id.btnFormatHybride) state.format = "hybride";
        else state.format = null;

        state.gouvernoratId = selectedGouvernoratId;
        state.aroundMe = binding.switchAroundMe.isChecked();
        state.radiusKm = (int) binding.sliderRadius.getValue();
        state.availableOnly = binding.switchAvailableOnly.isChecked();

        int checkedSort = binding.toggleGroupSort.getCheckedButtonId();
        if (checkedSort == R.id.btnSortDistance) state.tri = "distance";
        else if (checkedSort == R.id.btnSortPrice) state.tri = "prix";
        else state.tri = null;

        if (listener != null) {
            listener.onApplyFilters(state);
        }
        dismiss();
    }

    private void resetFilters() {
        if (listener != null) {
            listener.onApplyFilters(new FilterState());
        }
        dismiss();
    }
}
