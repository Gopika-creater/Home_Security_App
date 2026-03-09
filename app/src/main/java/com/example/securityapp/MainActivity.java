package com.example.securityapp;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;

public class MainActivity extends AppCompatActivity {

    private static final String DB_APP_NAME = "DatabaseProject";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 1. Request Notifications Permission (Android 13+)
        checkNotificationPermissions();

        // 2. Init Firebase
        initializeSecondaryFirebase();

        // 3. Logic for Service and UI
        if (savedInstanceState == null) {
            if (FirebaseAuth.getInstance().getCurrentUser() != null) {
                // User is logged in: Start Service and go Home
                startSecurityService();
                replaceFragment(new HomeFragment());
            } else {
                // No user: Go to Login
                replaceFragment(new LoginFragment());
            }
        }
    }

    private void startSecurityService() {
        Intent serviceIntent = new Intent(this, SecurityService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
    }

    private void checkNotificationPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }

    private void initializeSecondaryFirebase() {
        FirebaseOptions options = new FirebaseOptions.Builder()
                .setApiKey("AIzaSyCuctrA1JIpbd6RzQYHw3otFE7Hjmj4qqg")
                .setApplicationId("1:541845601920:web:1513d468543e69464df065")
                .setDatabaseUrl("https://fingerprint-enabled-access-default-rtdb.firebaseio.com")
                .build();

        boolean exists = false;
        for (FirebaseApp app : FirebaseApp.getApps(this)) {
            if (app.getName().equals(DB_APP_NAME)) {
                exists = true;
                break;
            }
        }

        if (!exists) {
            FirebaseApp.initializeApp(this, options, DB_APP_NAME);
        }
    }

    public void replaceFragment(Fragment fragment) {
        if (isFinishing() || isDestroyed()) return;
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.frame_layout, fragment)
                .commitAllowingStateLoss();
    }
}