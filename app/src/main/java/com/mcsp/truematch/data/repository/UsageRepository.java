package com.mcsp.truematch.data.repository;

import com.google.android.gms.tasks.Task;
import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;

public class UsageRepository {

    private final FirestoreDataSource firestore;

    public UsageRepository(FirestoreDataSource firestoreDataSource) {
        this.firestore = firestoreDataSource;
    }

    public Task<Void> saveDailyUsage(String userId, long totalMs, long timestampMs) {
        return firestore.saveDailyAppUsage(userId, totalMs, timestampMs);
    }

    // UsageRepository.java
    public Task<Long> getDailyUsageTotal(String userId, long timestampMs) {
        return firestore.getDailyAppUsageTotal(userId, timestampMs);
    }


}
