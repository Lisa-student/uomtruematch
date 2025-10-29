// com/mcsp/truematch/data/model/MessageDto.java
package com.mcsp.truematch.data.model;

import com.google.firebase.Timestamp;

import java.util.Map;

public class MessageDto {
    private String senderId;
    private String text;          // 普通文本消息
    private String type;          // "text" | "date_invite" | "date_response" | "checkin"
    private Timestamp timestamp;

    // ---- 可选：约会相关 ----
    private String inviteId;              // dates/{id}
    private Map<String, Object> date;     // { timeIso: "...", location: "..." }
    private String status;                // "pending" | "accepted" | "declined"

    public MessageDto() {
    }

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

    public String getInviteId() {
        return inviteId;
    }

    public void setInviteId(String inviteId) {
        this.inviteId = inviteId;
    }

    public Map<String, Object> getDate() {
        return date;
    }

    public void setDate(Map<String, Object> date) {
        this.date = date;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
