package com.mcsp.truematch.data.remote.firebase;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.mcsp.truematch.data.model.LocationDto;
import com.mcsp.truematch.data.model.UserDto;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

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

    public Task<HashMap<String, Object>> getMatchingScores(String userId, String otherUserId) {
        return firestore.collection("users")
                .document(userId)
                .collection("score")
                .document(otherUserId)
                .get()
                .continueWith(task -> {
                    if (!task.isSuccessful() || task.getResult() == null) {
                        throw task.getException();
                    }
                    Map<String, Object> data = task.getResult().getData();
                    // Return “whatever is there” preserving nulls/numbers
                    return data == null ? new HashMap<>() : new HashMap<>(data);
                });
    }

    public Task<Void> saveDailySteps(String userId, long totalSteps, long timestampMillis) {
        String dateKey = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(new Date(timestampMillis));

        DocumentReference dailyDoc = firestore.collection("users")
                .document(userId)
                .collection("steps")
                .document(dateKey);

        Map<String, Object> data = new HashMap<>();
        data.put("totalSteps", totalSteps);
        data.put("timestamp", timestampMillis);

        // Overwrite or merge the daily total
        return dailyDoc.set(data, com.google.firebase.firestore.SetOptions.merge());
    }

    // Save/overwrite the total foreground time for the given day
    public Task<Void> saveDailyAppUsage(String userId, long totalMillis, long timestampMillis) {
        String dateKey = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                .format(new java.util.Date(timestampMillis));

        com.google.firebase.firestore.DocumentReference doc = firestore.collection("users")
                .document(userId)
                .collection("app_usage")
                .document(dateKey);

        java.util.Map<String, Object> data = new java.util.HashMap<>();
        data.put("totalSeconds", totalMillis/1000);
        data.put("timestamp", timestampMillis);

        return doc.set(data, com.google.firebase.firestore.SetOptions.merge());
    }

    public Task<Long> getDailyAppUsageTotal(String userId, long timestampMillis) {
        String dateKey = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                .format(new java.util.Date(timestampMillis));

        return firestore.collection("users")
                .document(userId)
                .collection("app_usage")
                .document(dateKey)
                .get()
                .continueWith(task -> {
                    if (!task.isSuccessful() || task.getResult() == null || !task.getResult().exists()) {
                        return 0L;
                    }
                    Object val = task.getResult().get("totalSeconds");
                    if (val instanceof Number) return ((Number) val).longValue() * 1000;
                    try {
                        return Long.parseLong(String.valueOf(val));
                    } catch (Exception ignore) {
                        return 0L;
                    }
                });
    }

    public Task<HashMap<String, Object>> getNormalizedScores(String userId) {
        return firestore.collection("users")
                .document(userId)
                .get()
                .continueWith(task -> {
                    if (!task.isSuccessful() || task.getResult() == null) {
                        throw task.getException();
                    }
                    Map<String, Object> root = task.getResult().getData();
                    if (root == null) return new HashMap<>();
                    Object scores = root.get("normalized_scores");
                    if (scores instanceof Map) {
                        return new HashMap<>((Map<String, Object>) scores);
                    } else {
                        return new HashMap<>();
                    }
                });

    }

    public Task<Void> updateUser(String userId, Map<String, Object> updates) {
        return firestore.collection("users").document(userId).update(updates);
    }


}
