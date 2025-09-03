package com.example.chatapp;

public class Message {
    private String sender;
    private String text;
    private long timestamp;
    private boolean isSent;

    public Message(String sender, String text, long timestamp, boolean isSent) {
        this.sender = sender;
        this.text = text;
        this.timestamp = timestamp;
        this.isSent = isSent;
    }

    public String getSender() { return sender; }
    public String getText() { return text; }
    public long getTimestamp() { return timestamp; }
    public boolean isSent() { return isSent; }
} 
