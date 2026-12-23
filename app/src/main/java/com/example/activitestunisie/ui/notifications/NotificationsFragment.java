package com.example.activitestunisie.ui.notifications;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.activitestunisie.data.model.NotificationItem;
import com.example.activitestunisie.data.repository.AppRepository;
import com.example.activitestunisie.data.repository.ResultCallback;
import com.example.activitestunisie.databinding.FragmentNotificationsBinding;
import com.example.activitestunisie.ui.auth.AuthActivity;
import com.example.activitestunisie.ui.detail.DetailActivity;
import com.example.activitestunisie.util.SessionManager;
import com.google.android.material.snackbar.Snackbar;
import java.util.List;

public class NotificationsFragment extends Fragment {
    private FragmentNotificationsBinding binding;
    private AppRepository repository;
    private SessionManager sessionManager;
    private NotificationAdapter adapter;

    private boolean isViewAvailable() {
        return isAdded() && binding != null && getView() != null;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentNotificationsBinding.inflate(inflater, container, false);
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
        setupMarkAllRead();
        loadNotifications();
    }

    private void setupAdapter() {
        adapter = new NotificationAdapter(requireContext(), notification -> {
            repository.markNotificationRead(notification.getId(), new ResultCallback<Boolean>() {
                @Override
                public void onSuccess(Boolean data) {
                    if (!isViewAvailable()) return;
                    notification.setLue(true);
                    adapter.notifyDataSetChanged();
                }

                @Override
                public void onError(String errorMessage) {}
            });

            if (notification.getActiviteId() != null && notification.getActiviteId() > 0) {
                Intent intent = new Intent(requireContext(), DetailActivity.class);
                intent.putExtra("activite_id", notification.getActiviteId());
                startActivity(intent);
            }
        });

        binding.rvNotifications.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvNotifications.setAdapter(adapter);
    }

    private void setupSwipeRefresh() {
        binding.swipeRefresh.setOnRefreshListener(this::loadNotifications);
    }

    private void setupMarkAllRead() {
        binding.btnMarkAllRead.setOnClickListener(v -> {
            repository.markNotificationRead(null, new ResultCallback<Boolean>() {
                @Override
                public void onSuccess(Boolean data) {
                    if (!isViewAvailable()) return;
                    loadNotifications();
                }

                @Override
                public void onError(String errorMessage) {
                    if (!isViewAvailable()) return;
                    Snackbar.make(binding.getRoot(), errorMessage, Snackbar.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void loadNotifications() {
        if (!isViewAvailable()) return;
        binding.pbLoading.setVisibility(View.VISIBLE);
        binding.layoutEmpty.setVisibility(View.GONE);

        repository.getNotifications(new ResultCallback<List<NotificationItem>>() {
            @Override
            public void onSuccess(List<NotificationItem> data) {
                if (!isViewAvailable()) return;
                binding.pbLoading.setVisibility(View.GONE);
                binding.swipeRefresh.setRefreshing(false);
                adapter.setNotifications(data);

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
