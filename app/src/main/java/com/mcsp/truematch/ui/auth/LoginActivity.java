package com.mcsp.truematch.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseUser;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.remote.firebase.FirebaseAuthDataSource;
import com.mcsp.truematch.data.repository.AuthRepository;
import com.mcsp.truematch.data.repository.SessionManager;
import com.mcsp.truematch.ui.UserDetailsActivity;
import com.mcsp.truematch.ui.ThisIsMeActivity;  // ✅ 别忘了导入
import com.mcsp.truematch.ui.chats.ChatActivity;
import com.mcsp.truematch.ui.chats.ChatListActivity;
import com.mcsp.truematch.ui.chats.ChatListAdapter;
import com.mcsp.truematch.ui.discovery.DiscoveryActivity;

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
            String email = inputEmail.getText().toString().trim();
            String password = inputPassword.getText().toString().trim();

            if (email.isEmpty()) {
                Toast.makeText(this, "❌ Please enter your email", Toast.LENGTH_SHORT).show();
                return;
            }

            if (password.isEmpty()) {
                Toast.makeText(this, "❌ Please enter your password", Toast.LENGTH_SHORT).show();
                return;
            }

            authRepository.loginUser(email, password).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(this, "✅ Login successful", Toast.LENGTH_SHORT).show();

                    FirebaseUser currentUser = authRepository.getCurrentUser();
                    SessionManager.setLoggedInUser(currentUser);
                    // ! TODO: onLogout add -> SessionManager.clearSession();
                    if (currentUser != null) {
                        // Was before UserDetailsActivity
                        Intent intent = new Intent(this, UserDetailsActivity.class);
                        intent.putExtra(UserDetailsActivity.EXTRA_USER_ID, currentUser.getUid());
                        startActivity(intent);
                        finish();
                    }
                } else {
                    Toast.makeText(this, "❌ " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        });

        // Navigate to ThisIsMeActivity instead of RegisterActivity
        btnGoToRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, ThisIsMeActivity.class);
            startActivity(intent);
        });
    }
}