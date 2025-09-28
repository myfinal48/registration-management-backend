package com._projects.registration.model.chat;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Builder 
public class ChatMessage {

    private MessageType type; 
    private String content;
    private String sender;
    private String recipient;
    private Instant timestamp;

    public enum MessageType {
        CHAT,
        JOIN, 
        LEAVE
    }

    public ChatMessage() {
        this.timestamp = Instant.now();
    }

    public ChatMessage(MessageType type, String content, String sender, String recipient, Instant timestamp) {
        this.type = type;
        this.content = content;
        this.sender = sender;
        this.recipient = recipient;
        this.timestamp = (timestamp != null) ? timestamp : Instant.now();
    }
}