package com.mcsp.truematch.data.repository;

import com.google.android.gms.tasks.Task;
import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;

public class StepsRepository {

    private final FirestoreDataSource firestore;

    public StepsRepository(FirestoreDataSource firestoreDataSource) {
        this.firestore = firestoreDataSource;
    }

    public Task<Void> saveDailySteps(String userId, long totalSteps, long timestampMillis) {
        return firestore.saveDailySteps(userId, totalSteps, timestampMillis);
    }
}
