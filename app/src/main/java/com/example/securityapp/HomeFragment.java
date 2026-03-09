package com.example.securityapp;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.FirebaseApp;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import java.util.HashMap;

public class HomeFragment extends Fragment {

    private WebView camWebView;
    private FloatingActionButton fab;
    // Replace with your ESP32 IP address
    private String esp32Url = "http://192.168.43.182";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        // Initialize UI elements from the fragment layout
        camWebView = view.findViewById(R.id.camWebView);
        fab = view.findViewById(R.id.fab);
        Toolbar toolbar = view.findViewById(R.id.toolbar);

        // Setup WebView for ESP32 Stream
        camWebView.setWebViewClient(new WebViewClient());
        camWebView.getSettings().setJavaScriptEnabled(true);
        camWebView.loadUrl(esp32Url);

        fab.setOnClickListener(v -> showBottomDialog());

        return view;
    }

    private void showBottomDialog() {
        Dialog dialog = new Dialog(getContext());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.bottomsheetlayout);

        LinearLayout otp = dialog.findViewById(R.id.OTP);
        LinearLayout logout = dialog.findViewById(R.id.logout);
        LinearLayout logs= dialog.findViewById(R.id.log);


        otp.setOnClickListener(v -> {
            dialog.dismiss();
            showConsentDialog();
        });

        // 2. Set listener for Logs
        logs.setOnClickListener(v -> {
            dialog.dismiss();
            if (getActivity() != null) {
                ((MainActivity) getActivity()).replaceFragment(new LogFragment());
            }
        });


        logout.setOnClickListener(v -> {
            dialog.dismiss();
            FirebaseAuth.getInstance().signOut();
            // Tell MainActivity to swap to LoginFragment
            ((MainActivity) getActivity()).replaceFragment(new LoginFragment());
        });

        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setGravity(Gravity.BOTTOM);
        }
    }

    private void showOtpDialog() {
        Dialog otpDialog = new Dialog(getContext());
        otpDialog.setContentView(R.layout.dialog_box);

        if (otpDialog.getWindow() != null) {
            otpDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        EditText guestName = otpDialog.findViewById(R.id.etGuestName);
        EditText guestDuration = otpDialog.findViewById(R.id.GuestDuration); // GET DURATION VIEW
        Button sendOtp = otpDialog.findViewById(R.id.btnSendOtp);

        sendOtp.setOnClickListener(v -> {
            String name = guestName.getText().toString().trim();
            String duration = guestDuration.getText().toString().trim(); // GET STRING VALUE

            if (!name.isEmpty() && !duration.isEmpty()) {
                try {
                    FirebaseApp dbApp = FirebaseApp.getInstance("DatabaseProject");
                    DatabaseReference rootRef = FirebaseDatabase.getInstance(dbApp).getReference();

                    String logId = rootRef.child("logs").push().getKey();
                    HashMap<String, Object> childUpdates = new HashMap<>();

                    // Update Guest Info with Duration
                    childUpdates.put("/guest/name", name);
                    childUpdates.put("/guest/duration", duration); // UPDATING DURATION IN FIREBASE
                    childUpdates.put("/guest/decision", "approved"); // UPDATING DECISION IN FIREBASE
                    childUpdates.put("/doorSystem/decision", "approved");

                    // Prepare Log Entry
                    HashMap<String, Object> logData = new HashMap<>();
                    logData.put("event", "OTP Generated");
                    logData.put("result", "Approved: " + name + " for " + duration + " mins");
                    logData.put("timestamp", System.currentTimeMillis());

                    if (logId != null) {
                        childUpdates.put("/logs/" + logId, logData);
                    }

                    rootRef.updateChildren(childUpdates)
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(getContext(), "Access Approved & OTP Sent!", Toast.LENGTH_SHORT).show();
                                otpDialog.dismiss();
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            });

                } catch (IllegalStateException e) {
                    Toast.makeText(getContext(), "Database not initialized!", Toast.LENGTH_SHORT).show();
                }
            } else {
                if (name.isEmpty()) guestName.setError("Name required");
                if (duration.isEmpty()) guestDuration.setError("Duration required");
            }
        });

        otpDialog.show();
    }
    private void showConsentDialog() {
        Dialog consentDialog = new Dialog(getContext());
        consentDialog.setContentView(R.layout.consent_form);

        if (consentDialog.getWindow() != null) {
            consentDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        Button btnApprove = consentDialog.findViewById(R.id.btnApproveAccess);
        Button btnDeny = consentDialog.findViewById(R.id.btnDenyAccess);

        btnApprove.setOnClickListener(v -> {
            consentDialog.dismiss();
            showOtpDialog();
        });

        btnDeny.setOnClickListener(v -> {
            try {
                // 1. Get the Secondary Database reference
                com.google.firebase.FirebaseApp dbApp = com.google.firebase.FirebaseApp.getInstance("DatabaseProject");
                com.google.firebase.database.DatabaseReference rootRef =
                        com.google.firebase.database.FirebaseDatabase.getInstance(dbApp).getReference();

                // 2. Prepare the updates for multiple tables
                java.util.HashMap<String, Object> denyUpdates = new java.util.HashMap<>();

                // Setting "decision" to "denied" in both tables
                denyUpdates.put("guest/decision", "denied");
                denyUpdates.put("doorSystem/decision", "denied");

                // 3. Optional: Log the denial event so it shows up in your LogFragment
                String logId = rootRef.child("logs").push().getKey();
                if (logId != null) {
                    java.util.HashMap<String, Object> logData = new java.util.HashMap<>();
                    logData.put("event", "Access Denied");
                    logData.put("result", "Manual rejection by user");
                    logData.put("timestamp", System.currentTimeMillis());
                    denyUpdates.put("logs/" + logId, logData);
                }

                // 4. Push the updates to Firebase
                rootRef.updateChildren(denyUpdates).addOnSuccessListener(aVoid -> {
                    consentDialog.dismiss();
                    Toast.makeText(getContext(), "Access Denied & Database Updated", Toast.LENGTH_SHORT).show();
                }).addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });

            } catch (IllegalStateException e) {
                Toast.makeText(getContext(), "Database not initialized!", Toast.LENGTH_SHORT).show();
                consentDialog.dismiss();
            }
        });

        consentDialog.show();
    }
}