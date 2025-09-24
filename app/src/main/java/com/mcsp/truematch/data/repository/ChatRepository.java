package com.mcsp.truematch.data.repository;

import android.util.Log;
import android.widget.Toast;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;
import com.mcsp.truematch.data.model.ChatThread;
import com.mcsp.truematch.data.model.MessageDto;
import com.mcsp.truematch.ui.chats.ChatActivity;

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

    public void checkAndSendMessage(String currentUserId, String otherUserId, String text) {
        String chatId = getChatId(currentUserId, otherUserId);
        DocumentReference chatRef = firestore.collection("chats").document(chatId);

        chatRef.collection("messages")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .limit(2)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (querySnapshot.isEmpty()) {
                        // ✅ No messages yet → allow first message
                        sendMessage(chatRef, currentUserId, otherUserId, text);
                    } else if (querySnapshot.size() == 1) {
                        MessageDto firstMsg = querySnapshot.getDocuments()
                                .get(0)
                                .toObject(MessageDto.class);

                        if (firstMsg != null && firstMsg.getSenderId().equals(currentUserId)) {
                            // ❌ Same sender already sent first message → block
                            System.out.println("⚠️ User tried to send multiple first messages before reply.");
                        } else {
                            // ✅ First message is from other user → allow reply
                            sendMessage(chatRef, currentUserId, otherUserId, text);
                        }
                    } else {
                        // ✅ Already more than 1 message → normal chatting allowed
                        sendMessage(chatRef, currentUserId, otherUserId, text);
                    }
                })
                .addOnFailureListener(e -> {
                    System.out.println("❌ Failed to check first-message rule: " + e.getMessage());
                });
    }

    public void sendMessage(DocumentReference chatRef, String senderId, String otherUserId, String text) {
        MessageDto msg = new MessageDto(senderId, text, "text", Timestamp.now());

        // Save message
        chatRef.collection("messages").add(msg);

        // Update chat root doc
        Map<String, Object> chatData = new HashMap<>();
        chatData.put("lastMessage", text);
        chatData.put("lastTimestamp", Timestamp.now());
        chatData.put("participants", Arrays.asList(senderId, otherUserId));
        chatData.put("unreadBy", otherUserId);

        chatRef.set(chatData, SetOptions.merge());
    }

    // AFTER ✅ in ChatRepository
    public void listenForChatThreads(String currentUserId,
                                     EventListener<List<ChatThread>> listener) {
        firestore.collection("chats")
                .whereArrayContains("participants", currentUserId)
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
                                if (!id.equals(currentUserId)) {
                                    thread.setOtherUserId(id);

                                    // Fetch name once and attach
                                    firestore.collection("users")
                                            .document(id)
                                            .get()
                                            .addOnSuccessListener(userDoc -> {
                                                if (userDoc.exists()) {
                                                    String first = userDoc.getString("firstName");
                                                    String last  = userDoc.getString("lastName");
                                                    thread.setOtherUserName(first + " " + last);
                                                } else {
                                                    thread.setOtherUserName("Unknown User");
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


    // ⬇️ new method replaces direct Firestore query in activity
    public void listenForChatThreads(ChatThreadsCallback callback) {
        firestore.collection("chats")
                .whereArrayContains("participants", SessionManager.getLoggedInUser().getUid())
                .orderBy("lastTimestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null) {
                        Log.e("ChatRepository", "❌ Error loading chats", e);
                        callback.onResult(new ArrayList<>());   // 🔧 return empty on error
                        return;
                    }

                    List<ChatThread> threads = snap.toObjects(ChatThread.class);

                    // ⬇️ resolve names here (new logic, not in adapter anymore)
                    for (ChatThread thread : threads) {
                        String otherUserId = getOtherUserId(thread.getParticipants());
                        if (!otherUserId.isEmpty()) {
                            firestore.collection("users")
                                    .document(otherUserId)
                                    .get()
                                    .addOnSuccessListener(doc -> {
                                        if (doc.exists()) {
                                            String firstName = doc.getString("firstName");
                                            String lastName  = doc.getString("lastName");
                                            thread.setOtherUserName(firstName + " " + lastName); // ⬅️ new
                                        } else {
                                            thread.setOtherUserName("Unknown User");
                                        }
                                        callback.onResult(threads); // 🔄 update list
                                    })
                                    .addOnFailureListener(err -> {
                                        thread.setOtherUserName("Unknown User");
                                        callback.onResult(threads);
                                    });
                        }
                    }
                });
    }

    public void markChatAsRead(String chatId) {
        firestore.collection("chats")
                .document(chatId)
                .update("unreadBy", null);
    }

    private String getOtherUserId(List<String> participants) {
        if (participants == null) return "";
        for (String id : participants) {
            if (!id.equals(SessionManager.getLoggedInUser().getUid())) {   // currentUserId is your logged-in user
                return id;
            }
        }
        return "";
    }

//
//    // In ChatRepository
//    public Task<List<ChatDto>> getChatsForUser(String currentUid) {
//        FirebaseFirestore db = FirebaseFirestore.getInstance();
//        return db.collection("chats")
//                .whereArrayContains("participants", currentUid)
//                .get()
//                .continueWithTask(task -> {
//                    if (!task.isSuccessful()) throw task.getException();
//
//                    List<ChatDto> chats = new ArrayList<>();
//                    List<Task<DocumentSnapshot>> userFetches = new ArrayList<>();
//
//                    for (DocumentSnapshot chatDoc : task.getResult()) {
//                        ChatDto dto = new ChatDto();
//                        dto.setChatId(chatDoc.getId());
//                        dto.setLastMessage(chatDoc.getString("lastMessage"));
//                        dto.setLastTimestamp(chatDoc.getDate("lastTimestamp"));
//
//                        List<String> participants = (List<String>) chatDoc.get("participants");
//                        String otherUid = participants.stream()
//                                .filter(uid -> !uid.equals(currentUid))
//                                .findFirst()
//                                .orElse(null);
//                        dto.setOtherUserId(otherUid);
//
//                        // async fetch for name
//                        if (otherUid != null) {
//                            userFetches.add(
//                                    db.collection("users").document(otherUid).get()
//                                            .addOnSuccessListener(userDoc -> {
//                                                if (userDoc.exists()) {
//                                                    String name = userDoc.getString("firstName") + " " + userDoc.getString("lastName");
//                                                    dto.setOtherUserName(name);
//                                                } else {
//                                                    dto.setOtherUserName("Unknown");
//                                                }
//                                            })
//                            );
//                        }
//                        chats.add(dto);
//                    }
//
//                    return Tasks.whenAll(userFetches).continueWith(t -> chats);
//                });

}
