package com.mcsp.truematch.data.repository;

import com.mcsp.truematch.data.model.LocationDto;
import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;
import com.google.android.gms.tasks.Task;

public class LocationRepository {
    private final FirestoreDataSource firestore;

    public LocationRepository(FirestoreDataSource firestore) {
        this.firestore = firestore;
    }

    public Task<Void> saveLocation(String userId, double latitude, double longitude) {
        LocationDto location = new LocationDto(latitude, longitude, new java.util.Date());
        return firestore.saveUserLocation(userId, location);
    }

}
