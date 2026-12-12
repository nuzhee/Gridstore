package com.gridstore.service;

import com.gridstore.model.ChatMessage;
import com.gridstore.model.PcBuild;
import org.springframework.stereotype.Service;
import org.springframework.web.context.annotation.SessionScope;

import java.util.ArrayList;
import java.util.List;

@Service
@SessionScope
public class BuildChat {
    private static final int MAX_MESSAGES = 12;
    private final AiService ai;
    private final List<ChatMessage> messages = new ArrayList<>();

    public BuildChat(AiService ai) {
        this.ai = ai;
    }

    public boolean isConfigured() {
        return ai.isConfigured();
    }

    public synchronized List<ChatMessage> getMessages() {
        return List.copyOf(messages);
    }

    public synchronized void send(String question, PcBuild build) {
        String answer = ai.ask(question, build, messages);
        messages.add(new ChatMessage("user", question));
        messages.add(new ChatMessage("assistant", answer));
        if (messages.size() > MAX_MESSAGES) {
            messages.removeFirst();
            messages.removeFirst();
        }
    }

    public synchronized void clear() {
        messages.clear();
    }
}
