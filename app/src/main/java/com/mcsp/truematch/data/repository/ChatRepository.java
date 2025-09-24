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

    public void checkAndSendMessage(String senderId, String receiverId, String text) {
        String chatId = getChatId(senderId, receiverId);
        DocumentReference chatRef = firestore.collection("chats").document(chatId);

        chatRef.collection("messages")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .limit(2)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (querySnapshot.isEmpty()) {
                        // ✅ No messages yet → allow first message
                        sendMessage(chatRef, senderId, receiverId, text);
                    } else if (querySnapshot.size() == 1) {
                        MessageDto firstMsg = querySnapshot.getDocuments()
                                .get(0)
                                .toObject(MessageDto.class);

                        if (firstMsg != null && firstMsg.getSenderId().equals(senderId)) {
                            // ❌ Same sender already sent first message → block
                            System.out.println("⚠️ User tried to send multiple first messages before reply.");
                        } else {
                            // ✅ First message is from other user → allow reply
                            sendMessage(chatRef, senderId, receiverId, text);
                        }
                    } else {
                        // ✅ Already more than 1 message → normal chatting allowed
                        sendMessage(chatRef, senderId, receiverId, text);
                    }
                })
                .addOnFailureListener(e -> {
                    System.out.println("❌ Failed to check first-message rule: " + e.getMessage());
                });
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
