package com.example.securityapp;



import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;

public class LoginFragment extends Fragment {

    private FirebaseAuth auth;

    private EditText emailBox;
    private EditText passwordBox;
    private Button loginBtn;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {

        View view = inflater.inflate(R.layout.fragment_login, container, false);

        auth = FirebaseAuth.getInstance();

        emailBox = view.findViewById(R.id.EmailBox);
        passwordBox = view.findViewById(R.id.PasswordBox);
        loginBtn = view.findViewById(R.id.LoginButton);

        loginBtn.setOnClickListener(v -> {
            String email = emailBox.getText().toString().trim();
            String password = passwordBox.getText().toString().trim();

            if (email.isEmpty()) {
                emailBox.setError("Email required");
                return;
            }
            if (password.isEmpty()) {
                passwordBox.setError("Password required");
                return;
            }

            loginUser(email, password);
        });

        return view;
    }

    // 🔵 AUTO LOGIN CHECK
    @Override
    public void onStart() {
        super.onStart();

        if (auth.getCurrentUser() != null) {
            openMainActivity();
        }
    }

    // 🔵 LOGIN FUNCTION
    private void loginUser(String email, String password) {
        loginBtn.setEnabled(false);
        loginBtn.setText("Logging in...");

        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {

                    loginBtn.setEnabled(true);
                    loginBtn.setText("Login");

                    if (task.isSuccessful()) {
                        Toast.makeText(
                                getContext(),
                                "Login Successful",
                                Toast.LENGTH_SHORT
                        ).show();
                        openMainActivity();
                    } else {
                        Toast.makeText(
                                getContext(),
                                "Error: " + task.getException().getMessage(),
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    // 🔵 OPEN MAIN ACTIVITY
    private void openMainActivity() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).replaceFragment(new HomeFragment());
        }
    }
}
