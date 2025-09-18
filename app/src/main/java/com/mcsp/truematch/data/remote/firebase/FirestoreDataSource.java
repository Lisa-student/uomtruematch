package com.mcsp.truematch.data.remote.firebase;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.mcsp.truematch.data.model.LocationDto;
import com.mcsp.truematch.data.model.UserDto;

import java.text.SimpleDateFormat;
import java.util.Locale;

public class FirestoreDataSource {

    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    public Task<Void> saveUser(UserDto user) {
        return firestore.collection("users").document(user.getUserID()).set(user);
    }

    public Task<DocumentSnapshot> getUser(String userId) {
        return firestore.collection("users").document(userId).get();
    }

    public Task<Void> saveUserLocation(String userId, LocationDto location) {
        String dateKey = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(location.getTimestamp());

        DocumentReference docRef = firestore.collection("users")
                .document(userId)
                .collection("locations")
                .document(dateKey)
                .collection("samples")
                .document(); // auto-ID for each sample

        return docRef.set(location);

    }


}
