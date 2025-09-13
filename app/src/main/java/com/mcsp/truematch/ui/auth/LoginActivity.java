package com.mcsp.truematch.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.mcsp.truematch.R;
import com.mcsp.truematch.data.remote.firebase.FirebaseAuthDataSource;
import com.mcsp.truematch.data.repository.AuthRepository;

public class LoginActivity extends AppCompatActivity {

    private AuthRepository authRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        authRepository = new AuthRepository(new FirebaseAuthDataSource());

        EditText inputEmail = findViewById(R.id.inputEmail);
        EditText inputPassword = findViewById(R.id.inputPassword);
        Button btnLogin = findViewById(R.id.btnLogin);
        Button btnGoToRegister = findViewById(R.id.btnGoToRegister);

        // Handle login
        btnLogin.setOnClickListener(v -> {
            String email = inputEmail.getText().toString();
            String password = inputPassword.getText().toString();

            authRepository.loginUser(email, password).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(this, "✅ Login successful", Toast.LENGTH_SHORT).show();

                    // TODO: Navigate to profile/dashboard page
                    // startActivity(new Intent(this, ProfileActivity.class));
                    // finish();
                } else {
                    Toast.makeText(this, "❌ " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        });

        // Navigate to RegisterActivity
        btnGoToRegister.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
        });
    }
}
