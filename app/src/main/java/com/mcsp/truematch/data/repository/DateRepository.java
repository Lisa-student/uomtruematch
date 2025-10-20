package com.mcsp.truematch.data.repository;

import androidx.annotation.NonNull;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;

/**
 * Firestore 集合：dates
 * 字段：
 *  - inviterId: String
 *  - inviteeId: String
 *  - timeIso  : String
 *  - location : String
 *  - status   : String ("pending" / "accepted" / "declined" / "expired")
 *  - updatedAt: server timestamp
 */
public class DateRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public interface VoidCallback {
        void onSuccess();
        void onError(@NonNull Exception e);
    }

    /** 发送完成后把新建的 dates 文档 id 回传 */
    public interface InviteIdCallback {
        void onSuccess(@NonNull String inviteDocId);
        void onError(@NonNull Exception e);
    }

    /** 发送新邀请：先把同一对方的旧 pending 设为 expired，再新建一条 pending（不关心新 id） */
    public void sendInviteAndExpireOld(
            @NonNull String inviterId,
            @NonNull String inviteeId,
            @NonNull String timeIso,
            @NonNull String location,
            @NonNull VoidCallback cb
    ) {
        sendInviteAndExpireOldReturnId(inviterId, inviteeId, timeIso, location, new InviteIdCallback() {
            @Override public void onSuccess(@NonNull String inviteDocId) { cb.onSuccess(); }
            @Override public void onError(@NonNull Exception e) { cb.onError(e); }
        });
    }

    /** 发送新邀请：先过期旧 pending，再新建 pending，并返回新文档 id */
    public void sendInviteAndExpireOldReturnId(
            @NonNull String inviterId,
            @NonNull String inviteeId,
            @NonNull String timeIso,
            @NonNull String location,
            @NonNull InviteIdCallback cb
    ) {
        db.collection("dates")
                .whereEqualTo("inviterId", inviterId)
                .whereEqualTo("inviteeId", inviteeId)
                .whereEqualTo("status", "pending")
                .get()
                .addOnSuccessListener(q -> {
                    WriteBatch batch = db.batch();

                    // 1) 过期所有旧 pending
                    for (DocumentSnapshot d : q.getDocuments()) {
                        batch.update(d.getReference(), mapOf(
                                "status", "expired",
                                "updatedAt", FieldValue.serverTimestamp()
                        ));
                    }

                    // 2) 新建当前这条 pending
                    DocumentReference newDoc = db.collection("dates").document();
                    Map<String, Object> newData = new HashMap<>();
                    newData.put("inviterId", inviterId);
                    newData.put("inviteeId", inviteeId);
                    newData.put("timeIso",   timeIso);
                    newData.put("location",  location);
                    newData.put("status",    "pending");
                    newData.put("updatedAt", FieldValue.serverTimestamp());
                    batch.set(newDoc, newData);

                    batch.commit()
                            .addOnSuccessListener(unused -> cb.onSuccess(newDoc.getId()))
                            .addOnFailureListener(cb::onError);
                })
                .addOnFailureListener(cb::onError);
    }

    /** 接收方接受邀请 */
    public void acceptInvite(@NonNull String inviteDocId, @NonNull VoidCallback cb) {
        db.collection("dates").document(inviteDocId)
                .update(mapOf("status", "accepted", "updatedAt", FieldValue.serverTimestamp()))
                .addOnSuccessListener(unused -> cb.onSuccess())
                .addOnFailureListener(cb::onError);
    }

    /** 接收方拒绝邀请 */
    public void declineInvite(@NonNull String inviteDocId, @NonNull VoidCallback cb) {
        db.collection("dates").document(inviteDocId)
                .update(mapOf("status", "declined", "updatedAt", FieldValue.serverTimestamp()))
                .addOnSuccessListener(unused -> cb.onSuccess())
                .addOnFailureListener(cb::onError);
    }

    // 小工具
    private static Map<String, Object> mapOf(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < kv.length - 1; i += 2) m.put(String.valueOf(kv[i]), kv[i + 1]);
        return m;
    }
}
