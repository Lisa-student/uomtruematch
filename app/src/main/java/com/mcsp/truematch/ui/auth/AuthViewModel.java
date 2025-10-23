package com.mcsp.truematch.ui.auth;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.mcsp.truematch.data.model.UserDto;
import com.mcsp.truematch.data.repository.AuthRepository;
import com.mcsp.truematch.data.repository.UserRepository;

import java.util.ArrayList;
import java.util.Date;
import java.util.Objects;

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

    public void registerUser(String email, String password, String firstName, String lastName) {

        authRepository.registerUser(email, password).addOnCompleteListener(authTask -> {
            if (authTask.isSuccessful() && authTask.getResult() != null) {

                UserDto newUser = emptyUserDto(email, firstName, lastName);

                userRepository.createUser(newUser).addOnCompleteListener(saveTask -> {
                    if (saveTask.isSuccessful()) {
                        registrationSuccess.setValue(true);
                    } else {
                        registrationError.setValue(Objects.requireNonNull(saveTask.getException()).getMessage());
                    }
                });

            } else {
                registrationError.setValue(Objects.requireNonNull(authTask.getException()).getMessage());
            }
        });
    }

    @NonNull
    private UserDto emptyUserDto(String email, String firstName, String lastName) {
        String userId = authRepository.getLoggedInUserId();

        return new UserDto(userId, email, firstName, lastName, null/**gender*/, null/**bibliograpgy*/, new ArrayList<>()/**languages*/, new Date()/**birthDate*/, null/**profileImg*/);
    }

}
