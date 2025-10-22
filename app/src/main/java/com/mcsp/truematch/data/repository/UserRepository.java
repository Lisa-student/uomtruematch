package com.mcsp.truematch.data.repository;

import android.net.Uri;

import com.google.android.gms.tasks.Task;
import com.mcsp.truematch.data.model.NormalizedScores;
import com.mcsp.truematch.data.model.UserDto;
import com.mcsp.truematch.data.remote.firebase.FirebaseStorageDataSource;
import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;

import java.util.HashMap;

public class UserRepository {

    private final FirestoreDataSource firestore;
    private final FirebaseStorageDataSource storage;

    public UserRepository(FirestoreDataSource firestoreDataSource, FirebaseStorageDataSource firebaseStorageDataSource) {
        this.firestore = firestoreDataSource;
        this.storage = firebaseStorageDataSource;
        UserDto.setScoreFetcher((userId, otherUserId) -> getMatchingScores(userId, otherUserId));
    }

    public Task<Void> createUser(UserDto user) {
        return firestore.saveUser(user);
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

    public Task<HashMap<String, Object>> getMatchingScores(String userId, String otherUserId) {
        return firestore.getMatchingScores(userId, otherUserId);
    }

    public Task<HashMap<String, Object>> getNormalizedScores(String userId) {
        return firestore.getNormalizedScores(userId);
    }

    public Task<Void> updateUser(String userId, java.util.Map<String, Object> updates) {
        return firestore.updateUser(userId, updates);
    }

}
