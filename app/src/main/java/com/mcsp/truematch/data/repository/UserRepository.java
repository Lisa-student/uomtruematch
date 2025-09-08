package com.mcsp.truematch.data.repository;

import android.net.Uri;

import com.google.android.gms.tasks.Task;
import com.mcsp.truematch.data.model.UserDto;
import com.mcsp.truematch.data.remote.firebase.FirebaseStorageDataSource;
import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;

public class UserRepository {

    private final FirestoreDataSource firestore;
    private final FirebaseStorageDataSource storage;

    public UserRepository(FirestoreDataSource firestoreDataSource, FirebaseStorageDataSource firebaseStorageDataSource) {
        this.firestore = firestoreDataSource;
        this.storage = firebaseStorageDataSource;
    }

    public Task<Void> createUser(UserDto user) {
        return firestore.saveUser(user);
    }

    public Task<Void> uploadProfileImage(UserDto user, Uri imageUri) {
        return storage.uploadProfileImage(user.getUserID(), imageUri).continueWithTask(task -> {
            Uri downloadUri = task.getResult();
            user.setProfileImageUrl(downloadUri.toString());
            return firestore.saveUser(user); // Update Firestore with image URL
        });
    }

    public Task<UserDto> getUser(String userId) {
        return firestore.getUser(userId).continueWith(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                return task.getResult().toObject(UserDto.class);
            } else {
                throw task.getException();
            }
        });
    }





}
