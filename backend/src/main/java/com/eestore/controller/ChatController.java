package com.eestore.controller;

import com.eestore.dto.Dtos.ChatReply;
import com.eestore.dto.Dtos.ChatRequest;
import com.eestore.service.ChatService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Help desk. Public so guests can ask before they register. */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/suggestions")
    public List<String> suggestions() {
        return ChatService.STARTERS;
    }

    @PostMapping
    public ChatReply ask(@RequestBody(required = false) ChatRequest request) {
        String message = request == null ? "" : request.message();
        return chatService.reply(message);
    }
}
