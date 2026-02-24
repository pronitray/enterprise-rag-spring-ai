package com.portfolio.enterpriserag.controller;

import com.portfolio.enterpriserag.service.ChatService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
public class ChatController {
    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/search")
    public ResponseEntity<List<String>> search(@RequestParam("query") String query) {
        if (query == null || query.trim().isEmpty())
            return ResponseEntity.badRequest().build();

        List<String> relevantChunks = chatService.searchDatabase(query);
        return ResponseEntity.ok(relevantChunks);
    }

    @GetMapping("/ask")
    public ResponseEntity<String> askQuestion(@RequestParam("query") String query, @RequestParam(value = "chatId", defaultValue = "dev-test-thread") String chatId) {
        if (query == null || query.trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        String answer = chatService.generateAnswer(query, chatId);
        return ResponseEntity.ok(answer);
    }
}
