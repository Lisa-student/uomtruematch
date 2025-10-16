package com.mcsp.truematch.data.repository;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;
import com.mcsp.truematch.data.model.ChatThread;
import com.mcsp.truematch.data.model.MessageDto;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChatRepository {
    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    public String getChatId(String uid1, String uid2) {
        return (uid1.compareTo(uid2) < 0) ? uid1 + "_" + uid2 : uid2 + "_" + uid1;
    }

    public interface ChatThreadsCallback {
        void onResult(List<ChatThread> threads);
    }

    public void listenForMessages(String currentUserId, String otherUserId,
                                  com.google.firebase.firestore.EventListener<com.google.firebase.firestore.QuerySnapshot> listener) {
        String chatId = getChatId(currentUserId, otherUserId);
        firestore.collection("chats")
                .document(chatId)
                .collection("messages")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener(listener);
    }

    // com/mcsp/truematch/data/repository/ChatRepository.java
// 在类里添加：
    public interface SimpleCallback { void onComplete(@androidx.annotation.Nullable Exception e); }

    public void createDateInvite(String inviterId, String inviteeId,
                                 String timeIso, String location,
                                 SimpleCallback cb) {

        String chatId = getChatId(inviterId, inviteeId);
        DocumentReference chatRef = firestore.collection("chats").document(chatId);
        DocumentReference inviteRef = firestore.collection("dates").document();
        Timestamp now = Timestamp.now();

        Map<String, Object> invite = new HashMap<>();
        invite.put("chatId", chatId);
        invite.put("inviterId", inviterId);
        invite.put("inviteeId", inviteeId);
        invite.put("timeIso", timeIso);
        invite.put("location", location);
        invite.put("status", "pending");
        invite.put("createdAt", now);
        invite.put("updatedAt", now);

        firestore.runTransaction(tr -> {
            // 1) dates/{inviteId}
            tr.set(inviteRef, invite);

            // 2) chats/{chatId}/messages/…  -> type = date_invite
            Map<String, Object> msg = new HashMap<>();
            msg.put("type", "date_invite");
            msg.put("senderId", inviterId);
            msg.put("timestamp", now);
            msg.put("inviteId", inviteRef.getId());
            Map<String, Object> date = new HashMap<>();
            date.put("timeIso", timeIso);
            date.put("location", location);
            msg.put("date", date);
            tr.set(chatRef.collection("messages").document(), msg);

            // 3) 更新聊天根文档（用于线程列表）
            Map<String, Object> chatData = new HashMap<>();
            chatData.put("participants", Arrays.asList(inviterId, inviteeId));
            chatData.put("lastMessage", "Date invite sent");
            chatData.put("lastTimestamp", now);
            chatData.put("unreadBy", inviteeId);
            tr.set(chatRef, chatData, SetOptions.merge());

            return null;
        }).addOnSuccessListener(x -> {
            if (cb != null) cb.onComplete(null);
        }).addOnFailureListener(e -> {
            if (cb != null) cb.onComplete(e);
        });
    }


    public void checkAndSendMessage(String senderId, String receiverId, String text) {
        String chatId = getChatId(senderId, receiverId);
        DocumentReference chatRef = firestore.collection("chats").document(chatId);
        sendMessage(chatRef, senderId, receiverId, text); // 直接发送
    }

    public void sendMessage(DocumentReference chatRef, String senderId, String receiverId, String text) {
        MessageDto msg = new MessageDto(senderId, text, "text", Timestamp.now());

        // Save message
        chatRef.collection("messages").add(msg);

        // Update chat root doc
        Map<String, Object> chatData = new HashMap<>();
        chatData.put("lastMessage", text);
        chatData.put("lastTimestamp", Timestamp.now());
        chatData.put("participants", Arrays.asList(senderId, receiverId));
        chatData.put("unreadBy", receiverId);

        chatRef.set(chatData, SetOptions.merge());
    }

    public void listenForChatThreads(String senderId, EventListener<List<ChatThread>> listener) {
        firestore.collection("chats")
            .whereArrayContains("participants", senderId)
            .orderBy("lastTimestamp", Query.Direction.DESCENDING)
            .addSnapshotListener((snap, e) -> {

            if (e != null || snap == null) {
                listener.onEvent(Collections.emptyList(), e);
                return;
            }

            List<ChatThread> threads = new ArrayList<>();
            for (DocumentSnapshot doc : snap) {
                ChatThread thread = doc.toObject(ChatThread.class);

                if (thread != null && thread.getParticipants() != null) {
                    // Find the "other" user
                    for (String id : thread.getParticipants()) {
                        if (!id.equals(senderId)) {
                            thread.setReceiverUserId(id);

                            // Fetch name once and attach
                            firestore.collection("users").document(id).get().addOnSuccessListener(userDoc -> {

                                if (userDoc.exists()) {
                                    String first = userDoc.getString("firstName");
                                    String last  = userDoc.getString("lastName");
                                    thread.setReceiverUserName(first + " " + last);
                                } else {
                                    thread.setReceiverUserName("Unknown User");
                                }
                                // Notify adapter after enrichment
                                threads.add(thread);
                                listener.onEvent(threads, null);

                            });
                        }
                    }
                }
            }
        });
    }

    public void markChatAsRead(String chatId) {
        firestore.collection("chats").document(chatId).update("unreadBy", null);
    }

    private String getReceiverId(List<String> participants) {
        if (participants == null) return "";
        for (String id : participants) {
            if (!id.equals(SessionManager.getLoggedInUser().getUid())) {
                return id;
            }
        }
        return "";
    }

}
