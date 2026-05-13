package com.docusense.backend.service;

import com.docusense.backend.repository.FileMetadataRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class AiServiceTest {

    private AiService aiService;
    
    @Mock
    private FileMetadataRepository fileMetadataRepository;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        aiService = new AiService(fileMetadataRepository);
        ReflectionTestUtils.setField(aiService, "uploadDir", "target/test-uploads");
    }

    @Test
    void testGetChatResponseNoFile() {
        String result = aiService.getChatResponse("hello", null);
        assertEquals("Please upload a file first so I can answer questions about it!", result);
    }

    @Test
    void testGetChatResponseGreeting() {
        ReflectionTestUtils.setField(aiService, "openAiApiKey", "YOUR_OPENAI_API_KEY");
        String result = aiService.getChatResponse("hello", "test.pdf");
        assertTrue(result.contains("OpenAI Model Simulation"));
    }

    @Test
    void testGetChatResponseVideoMock() {
        ReflectionTestUtils.setField(aiService, "openAiApiKey", "YOUR_OPENAI_API_KEY");
        String result = aiService.getChatResponse("What is this video about?", "test.mp4");
        assertTrue(result.contains("OpenAI Model Simulation"));
    }

    @Test
    void testGenerateSummaryVideo() {
        String result = aiService.generateSummary("test.mp4");
        assertTrue(result.contains("Summary of Media"));
    }
}
