package com.docusense.backend.controller;

import com.docusense.backend.service.AiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final AiService aiService;

    @Autowired
    public ChatController(AiService aiService) {
        this.aiService = aiService;
    }

    @PostMapping("/ask")
    public ResponseEntity<Map<String, String>> askQuestion(@RequestBody Map<String, String> request) {
        String query = request.get("query");
        String fileName = request.get("fileName");
        
        String responseText = aiService.getChatResponse(query, fileName);
        
        Map<String, String> response = new HashMap<>();
        response.put("answer", responseText);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/summary")
    public ResponseEntity<Map<String, String>> getSummary(@RequestBody Map<String, String> request) {
        String fileName = request.get("fileName");
        String summaryText = aiService.generateSummary(fileName);
        
        Map<String, String> response = new HashMap<>();
        response.put("summary", summaryText);
        return ResponseEntity.ok(response);
    }
}
