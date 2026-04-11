package com.namazwaqt.live.api;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

public class NvidiaRequest {
    private String model;
    private List<Message> messages;

    @SerializedName("max_tokens")
    private int maxTokens;

    private double temperature;

    @SerializedName("top_p")
    private double topP;

    private boolean stream;

    public NvidiaRequest(String model, String userPrompt) {
        this.model = model;
        this.messages = Collections.singletonList(new Message("user", userPrompt));
        this.maxTokens = 512;
        this.temperature = 0.1;
        this.topP = 0.95;
        this.stream = false; // Non-streaming for simpler Retrofit handling
    }

    // --- Getters & Setters ---
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public List<Message> getMessages() { return messages; }
    public void setMessages(List<Message> messages) { this.messages = messages; }

    public int getMaxTokens() { return maxTokens; }
    public void setMaxTokens(int maxTokens) { this.maxTokens = maxTokens; }

    public double getTemperature() { return temperature; }
    public void setTemperature(double temperature) { this.temperature = temperature; }

    public double getTopP() { return topP; }
    public void setTopP(double topP) { this.topP = topP; }

    public boolean isStream() { return stream; }
    public void setStream(boolean stream) { this.stream = stream; }

    public static class Message {
        private String role;
        private String content;

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
    }
}
