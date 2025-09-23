package com.mcsp.truematch.ui.chats;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.mcsp.truematch.R;
import com.mcsp.truematch.data.repository.ChatRepository;
import com.mcsp.truematch.data.repository.SessionManager;

import java.util.ArrayList;

public class ChatListActivity extends AppCompatActivity {

    private ChatListAdapter adapter;
    private ChatRepository chatRepository;
    private String currentUserId;
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_list);

        currentUserId = SessionManager.getLoggedInUser().getUid();

        RecyclerView recycler = findViewById(R.id.recyclerChatThreads);
        recycler.setLayoutManager(new LinearLayoutManager(this));

        adapter = new ChatListAdapter(new ArrayList<>(), thread -> {
            String otherUserId = getOtherUserId(thread.getParticipants());
            Intent intent = new Intent(this, ChatActivity.class);
            intent.putExtra("receiverId", otherUserId);
            startActivity(intent);
        });
        recycler.setAdapter(adapter);

        chatRepository = new ChatRepository();

        chatRepository.listenForChatThreads(currentUserId, (threads, e) -> {
            adapter.setThreads(threads);
        });
    }

    private String getOtherUserId(java.util.List<String> participants) {
        for (String id : participants) {
            if (!id.equals(currentUserId)) return id;
        }
        return "";
    }
}
