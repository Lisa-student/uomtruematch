package com.mcsp.truematch.data.remote.firebase;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.mcsp.truematch.data.model.UserDto;

public class FirestoreDataSource {

    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    public Task<Void> saveUser(UserDto user) {
        return firestore.collection("users").document(user.getUserID()).set(user);
    }

    public Task<DocumentSnapshot> getUser(String userId) {
        return firestore.collection("users").document(userId).get();
    }

}
