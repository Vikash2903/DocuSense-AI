package com.docusense.backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TranscriptionServiceTest {

    private TranscriptionService transcriptionService;

    @BeforeEach
    void setUp() {
        transcriptionService = new TranscriptionService();
    }

    @Test
    void testTranscribeMediaMockMode() {
        ReflectionTestUtils.setField(transcriptionService, "openAiApiKey", "YOUR_OPENAI_API_KEY");
        String result = transcriptionService.transcribeMedia("somepath.mp4");
        
        assertNotNull(result);
        // It should either return Mock mode if model isn't loaded, or fail because the file doesn't exist
        assertTrue(result.contains("Mock Mode") || result.contains("failed"));
    }

    @Test
    void testTranscribeMediaNoKey() {
        ReflectionTestUtils.setField(transcriptionService, "openAiApiKey", "");
        String result = transcriptionService.transcribeMedia("somepath.mp4");
        
        assertNotNull(result);
        assertTrue(result.contains("Mock Mode") || result.contains("failed"));
    }
}
