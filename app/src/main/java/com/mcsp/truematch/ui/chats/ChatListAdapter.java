package com.mcsp.truematch.ui.chats;

import android.graphics.Color;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.mcsp.truematch.R;
import com.mcsp.truematch.data.model.ChatThread;
import com.mcsp.truematch.data.repository.SessionManager;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class ChatListAdapter extends RecyclerView.Adapter<ChatListAdapter.ViewHolder> {

    public interface OnChatClickListener {
        void onChatClick(ChatThread thread);
    }

    private List<ChatThread> threads;
    private final OnChatClickListener listener;

    public ChatListAdapter(List<ChatThread> threads, OnChatClickListener listener) {
        this.threads = threads;
        this.listener = listener;
    }

    public void setThreads(List<ChatThread> newThreads) {
        this.threads = newThreads;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat_thread, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ChatThread thread = threads.get(position);
        holder.bind(thread, listener);
    }

    @Override
    public int getItemCount() {
        return threads != null ? threads.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvLastMessage, tvTime;

        ViewHolder(View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvName);
            tvLastMessage = itemView.findViewById(R.id.tvLastMessage);
            tvTime = itemView.findViewById(R.id.tvTime);
        }

        void bind(ChatThread thread, OnChatClickListener listener) {
            tvName.setText(thread.getReceiverUserName() != null
                    ? thread.getReceiverUserName()
                    : "Unknown User");

            tvLastMessage.setText(thread.getLastMessage());

            if (thread.getLastTimestamp() != null) {
                String time = new SimpleDateFormat("HH:mm", Locale.getDefault())
                        .format(thread.getLastTimestamp().toDate());
                tvTime.setText(time);
            } else {
                tvTime.setText("");
            }

            if (thread.getUnreadBy() != null && thread.getUnreadBy().equals(SessionManager.getLoggedInUser().getUid())) {
                tvName.setTypeface(null, Typeface.BOLD); // bold for unread
                tvName.setTextColor(Color.rgb(28, 21, 52));
            } else {
                tvName.setTypeface(null, Typeface.NORMAL);
                tvName.setTextColor(Color.BLACK);
            }

            itemView.setOnClickListener(v -> listener.onChatClick(thread));
        }


    }
}
