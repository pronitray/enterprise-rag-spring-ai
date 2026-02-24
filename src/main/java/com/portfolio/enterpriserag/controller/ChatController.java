package com.portfolio.enterpriserag.controller;

import com.portfolio.enterpriserag.service.ChatService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
@CrossOrigin(origins = "*")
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

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> streamAsk(
            @RequestParam String query,
            @RequestParam(defaultValue = "default-thread") String chatId) {

        return chatService.generateStreamAnswer(query, chatId);
    }
}
