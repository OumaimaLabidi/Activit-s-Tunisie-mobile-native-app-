package com.example.activitestunisie;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;
import com.example.activitestunisie.data.model.User;
import com.example.activitestunisie.data.repository.AppRepository;
import com.example.activitestunisie.databinding.ActivityMainBinding;
import com.example.activitestunisie.ui.auth.AuthActivity;
import com.example.activitestunisie.ui.catalogue.CatalogueFragment;
import com.example.activitestunisie.ui.favoris.FavorisFragment;
import com.example.activitestunisie.ui.notifications.NotificationsFragment;
import com.example.activitestunisie.ui.organisateur.OrgActivitesFragment;
import com.example.activitestunisie.ui.organisateur.OrgDashboardFragment;
import com.example.activitestunisie.ui.profil.ProfilFragment;
import com.example.activitestunisie.ui.reservations.ReservationsFragment;
import com.example.activitestunisie.util.SessionManager;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private SessionManager sessionManager;
    private AppRepository repository;
    private Handler timerHandler;
    private Runnable timerRunnable;

    private boolean isOrganisateurMenu = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        sessionManager = SessionManager.getInstance(this);

        if (sessionManager.isNightMode()) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        }

        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = AppRepository.getInstance(this);
        repository.syncPendingActions();

        setupBottomNavigation();

        if (savedInstanceState == null) {
            loadDefaultFragment();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        User user = sessionManager.getUser();
        boolean shouldBeOrg = (user != null && user.isOrganisateur());
        if (shouldBeOrg != isOrganisateurMenu) {
            recreate();
        }
    }

    private void setupBottomNavigation() {
        User user = sessionManager.getUser();
        isOrganisateurMenu = (user != null && user.isOrganisateur());

        binding.bottomNavigation.getMenu().clear();
        if (isOrganisateurMenu) {
            binding.bottomNavigation.inflateMenu(R.menu.bottom_nav_org);
        } else {
            binding.bottomNavigation.inflateMenu(R.menu.bottom_nav_participant);
        }

        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_catalogue) {
                switchFragment(new CatalogueFragment());
                return true;
            } else if (itemId == R.id.nav_favoris) {
                if (!checkLoggedIn()) return false;
                switchFragment(new FavorisFragment());
                return true;
            } else if (itemId == R.id.nav_reservations) {
                if (!checkLoggedIn()) return false;
                switchFragment(new ReservationsFragment());
                return true;
            } else if (itemId == R.id.nav_dashboard) {
                if (!checkLoggedIn()) return false;
                switchFragment(new OrgDashboardFragment());
                return true;
            } else if (itemId == R.id.nav_mes_activites) {
                if (!checkLoggedIn()) return false;
                switchFragment(new OrgActivitesFragment());
                return true;
            } else if (itemId == R.id.nav_notifications) {
                if (!checkLoggedIn()) return false;
                switchFragment(new NotificationsFragment());
                return true;
            } else if (itemId == R.id.nav_profil) {
                if (!checkLoggedIn()) return false;
                switchFragment(new ProfilFragment());
                return true;
            }
            return false;
        });
    }

    private boolean checkLoggedIn() {
        if (!sessionManager.isLoggedIn()) {
            startActivity(new Intent(this, AuthActivity.class));
            return false;
        }
        return true;
    }

    private void loadDefaultFragment() {
        User user = sessionManager.getUser();
        // N'appelle que setSelectedItemId : l'écouteur s'occupe de charger le fragment (un seul chargement)
        if (user != null && user.isOrganisateur()) {
            binding.bottomNavigation.setSelectedItemId(R.id.nav_dashboard);
        } else {
            binding.bottomNavigation.setSelectedItemId(R.id.nav_catalogue);
        }
    }

    private void switchFragment(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}
