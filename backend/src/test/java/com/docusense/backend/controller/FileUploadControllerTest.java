package com.docusense.backend.controller;

import com.docusense.backend.repository.FileMetadataRepository;
import com.docusense.backend.service.FileStorageService;
import com.docusense.backend.service.TranscriptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class FileUploadControllerTest {

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private TranscriptionService transcriptionService;

    @Mock
    private FileMetadataRepository fileMetadataRepository;

    @InjectMocks
    private FileUploadController fileUploadController;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        org.springframework.test.util.ReflectionTestUtils.setField(fileUploadController, "uploadDir", "target/test-uploads");
    }

    @Test
    void testUploadFileDocument() {
        MockMultipartFile file = new MockMultipartFile("file", "test.pdf", "application/pdf", "test data".getBytes());
        when(fileStorageService.storeFile(any())).thenReturn("uuid-test.pdf");

        ResponseEntity<Map<String, String>> response = fileUploadController.uploadFile(file);

        assertEquals(200, response.getStatusCode().value());
        assertEquals("File uploaded successfully!", response.getBody().get("message"));
        assertEquals("uuid-test.pdf", response.getBody().get("fileName"));
        verify(fileStorageService, times(1)).storeFile(file);
        verify(transcriptionService, never()).transcribeMedia(anyString());
    }

    @Test
    void testUploadFileAudio() {
        MockMultipartFile file = new MockMultipartFile("file", "test.mp3", "audio/mpeg", "test data".getBytes());
        when(fileStorageService.storeFile(any())).thenReturn("uuid-test.mp3");
        when(transcriptionService.transcribeMedia(anyString())).thenReturn("test transcription");

        ResponseEntity<Map<String, String>> response = fileUploadController.uploadFile(file);

        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody().get("transcription"));
        assertEquals("test transcription", response.getBody().get("transcription"));
        verify(fileStorageService, times(1)).storeFile(file);
        verify(transcriptionService, times(1)).transcribeMedia(anyString());
    }
}
