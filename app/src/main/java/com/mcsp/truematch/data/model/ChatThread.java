package com.mcsp.truematch.data.model;

import com.google.firebase.Timestamp;

import java.util.List;

public class ChatThread {
    private List<String> participants;
    private String receiverUserId;
    private String receiverUserName;
    private String lastMessage;
    private Timestamp lastTimestamp;

    private String unreadBy;

    public ChatThread() {
    }

    public ChatThread(List<String> participants, String lastMessage, Timestamp lastTimestamp, String unreadBy) {
        this.participants = participants;
        this.lastMessage = lastMessage;
        this.lastTimestamp = lastTimestamp;
        this.unreadBy = unreadBy;
    }

    // getters & setters
    public List<String> getParticipants() {
        return participants;
    }

    public void setParticipants(List<String> participants) {
        this.participants = participants;
    }

    public String getLastMessage() {
        return lastMessage;
    }

    public void setLastMessage(String lastMessage) {
        this.lastMessage = lastMessage;
    }

    public Timestamp getLastTimestamp() {
        return lastTimestamp;
    }

    public void setLastTimestamp(Timestamp lastTimestamp) {
        this.lastTimestamp = lastTimestamp;
    }

    public String getReceiverUserName() {
        return receiverUserName;
    }

    public void setReceiverUserName(String receiverUserName) {
        this.receiverUserName = receiverUserName;
    }

    public String getReceiverUserId() {
        return receiverUserId;
    }

    public void setReceiverUserId(String otherUserName) {
        this.receiverUserId = receiverUserId;
    }

    public String getUnreadBy() {
        return unreadBy;
    }

    public void setUnreadBy(String unreadBy) {
        this.unreadBy = unreadBy;
    }

}
