package com.mcsp.truematch.ui.auth;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.mcsp.truematch.R;
import com.mcsp.truematch.data.remote.firebase.FirebaseAuthDataSource;
import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;
import com.mcsp.truematch.data.remote.firebase.FirebaseStorageDataSource;
import com.mcsp.truematch.data.repository.AuthRepository;
import com.mcsp.truematch.data.repository.UserRepository;

public class RegisterActivity extends AppCompatActivity {

    private AuthViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // Initialize dependencies manually (later you can use Hilt/Dagger)
        AuthRepository authRepo = new AuthRepository(new FirebaseAuthDataSource());
        UserRepository userRepo = new UserRepository(new FirestoreDataSource(), new FirebaseStorageDataSource());
        viewModel = new AuthViewModel(authRepo, userRepo);

        EditText inputEmail = findViewById(R.id.inputEmail);
        EditText inputPassword = findViewById(R.id.inputPassword);
        EditText inputFirstName = findViewById(R.id.inputFirstName);
        EditText inputLastName = findViewById(R.id.inputLastName);
        Button btnRegister = findViewById(R.id.btnRegister);

        btnRegister.setOnClickListener(v -> {
            String email = inputEmail.getText().toString();
            String password = inputPassword.getText().toString();
            String firstName = inputFirstName.getText().toString();
            String lastName = inputLastName.getText().toString();

            viewModel.registerUser(email, password, firstName, lastName);
        });

        // Observe registration result
        viewModel.getRegistrationSuccess().observe(this, success -> {
            if (Boolean.TRUE.equals(success)) {
                Toast.makeText(this, "✅ Registration successful!", Toast.LENGTH_SHORT).show();
                // TODO: Navigate to Profile screen
            }
        });

        viewModel.getRegistrationError().observe(this, error -> {
            if (error != null) {
                Toast.makeText(this, "❌ " + error, Toast.LENGTH_LONG).show();
            }
        });
    }
}

