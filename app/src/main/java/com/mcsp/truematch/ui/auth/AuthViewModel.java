package com.mcsp.truematch.ui.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.mcsp.truematch.data.model.UserDto;
import com.mcsp.truematch.data.repository.AuthRepository;
import com.mcsp.truematch.data.repository.UserRepository;

import java.util.ArrayList;
import java.util.Date;

public class AuthViewModel extends ViewModel {
    private final AuthRepository authRepository;
    private final UserRepository userRepository;

    private final MutableLiveData<Boolean> registrationSuccess = new MutableLiveData<>();
    private final MutableLiveData<String> registrationError = new MutableLiveData<>();

    public AuthViewModel(AuthRepository authRepository, UserRepository userRepository) {
        this.authRepository = authRepository;
        this.userRepository = userRepository;
    }

    public LiveData<Boolean> getRegistrationSuccess() {
        return registrationSuccess;
    }

    public LiveData<String> getRegistrationError() {
        return registrationError;
    }

    public void registerUser(String email, String password,
                             String firstName, String lastName) {

        authRepository.registerUser(email, password)
                .addOnCompleteListener(authTask -> {
                    if (authTask.isSuccessful() && authTask.getResult() != null) {
                        String userId = authRepository.getLoggedInUserId();

                        UserDto newUser = new UserDto(
                                userId,
                                email,
                                firstName,
                                lastName,
                                null, // gender
                                null, // biography
                                new ArrayList<>(), // languages
                                new Date(), // birthDate placeholder
                                null // profileImageUrl
                        );

                        userRepository.createUser(newUser)
                                .addOnCompleteListener(saveTask -> {
                                    if (saveTask.isSuccessful()) {
                                        registrationSuccess.setValue(true);
                                    } else {
                                        registrationError.setValue(saveTask.getException().getMessage());
                                    }
                                });

                    } else {
                        registrationError.setValue(authTask.getException().getMessage());
                    }
                });
    }
}
