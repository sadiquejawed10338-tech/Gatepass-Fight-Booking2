package com.gatepass.controller;

import com.gatepass.dto.ChatRequest;
import com.gatepass.dto.ChatResponse;
import com.gatepass.rag.ChatService;
import com.gatepass.security.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chat;

    @PostMapping
    public ChatResponse ask(@Valid @RequestBody ChatRequest req) {
        return chat.ask(CurrentUser.id(), req);
    }
}
