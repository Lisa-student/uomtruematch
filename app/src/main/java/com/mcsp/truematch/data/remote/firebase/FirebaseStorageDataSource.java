package com.mcsp.truematch.data.remote.firebase;

import android.net.Uri;

import com.google.android.gms.tasks.Task;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

public class FirebaseStorageDataSource {

    private final StorageReference storageReference = FirebaseStorage.getInstance().getReference();

    public Task<Uri> uploadProfileImage(String userId, Uri imageUri) {
        StorageReference userImageReference = storageReference.child("profile_images/" + userId + ".jpg");

        return userImageReference.putFile(imageUri).continueWithTask(task -> {
            if (!task.isSuccessful()) {
                throw task.getException();
            }
            // Return download URL after upload
            return userImageReference.getDownloadUrl();
            }
        );
    }

}
