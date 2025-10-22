package com.mcsp.truematch.data.repository;

import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseUser;
import com.mcsp.truematch.data.remote.firebase.FirebaseAuthDataSource;

public class AuthRepository {

    private final FirebaseAuthDataSource authDataSource;

    public AuthRepository(FirebaseAuthDataSource authDataSource) {
        this.authDataSource = authDataSource;
    }

    public Task<AuthResult> registerUser(String email, String password) {
        return authDataSource.signUp(email, password);
    }

    public Task<AuthResult> loginUser(String email, String password) {
        return authDataSource.login(email, password);
    }

    public String getLoggedInUserId() {
        return authDataSource.getCurrentUserId();
    }

    public FirebaseUser getCurrentUser() {
        return authDataSource.getCurrentUser();
    }

    public void logout() {
        authDataSource.logout();
    }

    public Task<Void> reauthenticateUser(String email, String password) {
        return authDataSource.reauthenticateUser(email, password);
    }

    public Task<Void> updatePassword(String newPassword) {
        return authDataSource.updatePassword(newPassword);
    }

    public Task<Void> updateEmail(String newEmail) {
        return authDataSource.updateEmail(newEmail);
    }

}
