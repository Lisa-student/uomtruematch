package com.example.datedemo;

import androidx.annotation.NonNull;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class FirestoreDao {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public FirestoreDao() {
        // Ensure anonymous sign-in once per install
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            FirebaseAuth.getInstance().signInAnonymously();
        }
    }

    // Document path: dates/{inviteId}
    public Task<Void> createOrMergeInvite(@NonNull String inviteId,
                                          @NonNull String fromUserId,
                                          @NonNull String whenIso) {
        Map<String, Object> data = new HashMap<>();
        data.put("inviteId", inviteId);
        data.put("from", fromUserId);
        data.put("when", whenIso);
        data.put("type", "dateInvite");
        // confirmations will be a map<string,string>
        return datesDoc(inviteId).set(data, com.google.firebase.firestore.SetOptions.merge());
    }

    public Task<Void> setDecision(@NonNull String inviteId,
                                  @NonNull String userId,
                                  @NonNull String decision /* "CONFIRMED" | "DECLINED" */) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("confirmations."+userId, decision);
        return datesDoc(inviteId).set(updates, com.google.firebase.firestore.SetOptions.merge());
    }
    // FirestoreDao.java  (add this method)
    public Task<Void> deleteInvite(@androidx.annotation.NonNull String inviteId) {
        return db.collection("dates").document(inviteId).delete();
    }

    private DocumentReference datesDoc(String id) {
        return db.collection("dates").document(id);
    }
}
