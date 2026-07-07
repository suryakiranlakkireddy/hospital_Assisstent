package com.prakash.hospitalchatbot.controller;

import com.prakash.hospitalchatbot.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/symptoms")
    public ResponseEntity<Map<String, Object>> processSymptoms(@RequestBody Map<String, String> body) {
        String symptoms = body.get("symptoms");
        Map<String, Object> response = chatService.processSymptoms(symptoms);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Spring Boot Hospital Chatbot Running!");
    }
}
