package com.example.securityapp;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class SecurityService extends Service {

    private static final String CHANNEL_ID = "SecurityMonitorChannel";
    private static final String DB_APP_NAME = "DatabaseProject";

    // Separate booleans for each listener to ignore initial values
    private boolean isFirstLogLoad = true;
    private boolean isFirstOtpLoad = true;

    @Override
    public void onCreate() {
        super.onCreate();
        initializeFirebase();
        setupListeners();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        createNotificationChannel();

        // This is the MANDATORY notification that stays in the status bar
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Security System Active")
                .setContentText("Monitoring door access and OTPs...")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setPriority(NotificationCompat.PRIORITY_LOW) // Stays silent
                .setOngoing(true)
                .build();

        startForeground(1, notification);

        return START_STICKY;
    }

    private void initializeFirebase() {
        FirebaseOptions options = new FirebaseOptions.Builder()
                .setApiKey("AIzaSyCuctrA1JIpbd6RzQYHw3otFE7Hjmj4qqg")
                .setApplicationId("1:541845601920:web:1513d468543e69464df065")
                .setDatabaseUrl("https://fingerprint-enabled-access-default-rtdb.firebaseio.com")
                .build();

        try {
            FirebaseApp.initializeApp(this, options, DB_APP_NAME);
        } catch (IllegalStateException e) {
            Log.d("Firebase", "App already initialized");
        }
    }

    private void setupListeners() {
        FirebaseApp dbApp = FirebaseApp.getInstance(DB_APP_NAME);
        DatabaseReference rootRef = FirebaseDatabase.getInstance(dbApp).getReference();

        // 1. Log Listener
        rootRef.child("logs").limitToLast(1).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (isFirstLogLoad) {
                    isFirstLogLoad = false;
                    return; // Ignore data existing at startup
                }
                for (DataSnapshot child : snapshot.getChildren()) {
                    processLogData(child.getValue());
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });

        // 2. OTP Listener
        rootRef.child("auth/owner/otp/value").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (isFirstOtpLoad) {
                    isFirstOtpLoad = false;
                    return; // Ignore data existing at startup
                }
                if (snapshot.exists()) {
                    String otpValue = String.valueOf(snapshot.getValue());
                    sendAlert("Secure Access OTP", "Your code is: " + otpValue, 102);
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void processLogData(Object value) {
        if (value instanceof String) {
            String logLine = (String) value;
            String[] parts = logLine.split("\\|");
            if (parts.length >= 5 && parts[1].equals("guest_approval")) {
                sendAlert("Access " + parts[3], parts[4] + " at the door.", 101);
            }
        }
    }

    private void sendAlert(String title, String content, int id) {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(content)
                .setPriority(NotificationCompat.PRIORITY_HIGH) // Makes it pop up
                .setDefaults(Notification.DEFAULT_ALL)
                .setAutoCancel(true);

        nm.notify(id, builder.build());
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Security Alerts", NotificationManager.IMPORTANCE_HIGH);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}