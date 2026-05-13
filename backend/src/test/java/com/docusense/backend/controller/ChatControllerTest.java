package com.docusense.backend.controller;

import com.docusense.backend.service.AiService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class ChatControllerTest {

    @Mock
    private AiService aiService;

    @InjectMocks
    private ChatController chatController;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testAskQuestion() {
        Map<String, String> request = new HashMap<>();
        request.put("query", "test query");
        request.put("fileName", "test.pdf");

        when(aiService.getChatResponse("test query", "test.pdf")).thenReturn("test response");

        ResponseEntity<Map<String, String>> response = chatController.askQuestion(request);

        assertEquals(200, response.getStatusCode().value());
        assertEquals("test response", response.getBody().get("answer"));
        verify(aiService, times(1)).getChatResponse("test query", "test.pdf");
    }

    @Test
    void testGetSummary() {
        Map<String, String> request = new HashMap<>();
        request.put("fileName", "test.pdf");

        when(aiService.generateSummary("test.pdf")).thenReturn("test summary");

        ResponseEntity<Map<String, String>> response = chatController.getSummary(request);

        assertEquals(200, response.getStatusCode().value());
        assertEquals("test summary", response.getBody().get("summary"));
        verify(aiService, times(1)).generateSummary("test.pdf");
    }
}
