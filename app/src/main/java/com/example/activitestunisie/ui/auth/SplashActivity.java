package com.example.activitestunisie.ui.auth;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.appcompat.app.AppCompatActivity;
import com.example.activitestunisie.MainActivity;
import com.example.activitestunisie.R;
import com.example.activitestunisie.data.model.User;
import com.example.activitestunisie.data.repository.AppRepository;
import com.example.activitestunisie.data.repository.ResultCallback;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        AppRepository.getInstance(this).checkMe(new ResultCallback<User>() {
            @Override
            public void onSuccess(User data) {
                if (isFinishing() || isDestroyed()) return;
                navigateNext();
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) return;
                navigateNext();
            }
        });
    }

    private void navigateNext() {
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Intent intent = new Intent(SplashActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        }, 1200);
    }
}
