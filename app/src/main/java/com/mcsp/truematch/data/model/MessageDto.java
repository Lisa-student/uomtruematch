package com.mcsp.truematch.data.model;

import com.google.firebase.Timestamp;

public class MessageDto {
    private String senderId;
    private String text;
    private String type; // "text", "image", later maybe "date-proposal"
    private Timestamp timestamp;

    public MessageDto() {}

    public MessageDto(String senderId, String text, String type, Timestamp timestamp) {
        this.senderId = senderId;
        this.text = text;
        this.type = type;
        this.timestamp = timestamp;
    }

    public String getSenderId() {
        return senderId;
    }
    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getText() {
        return text;
    }
    public void setText(String text) {
        this.text = text;
    }

    public String getType() {
        return type;
    }
    public void setType(String type) {
        this.type = type;
    }

    public Timestamp getTimestamp() {
        return timestamp;
    }
    public void setTimestamp(Timestamp timestamp) {
        this.timestamp = timestamp;
    }
}
