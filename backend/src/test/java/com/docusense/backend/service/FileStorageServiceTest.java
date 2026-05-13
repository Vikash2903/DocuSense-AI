package com.docusense.backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class FileStorageServiceTest {

    private FileStorageService fileStorageService;

    @BeforeEach
    void setUp() {
        fileStorageService = new FileStorageService();
        ReflectionTestUtils.setField(fileStorageService, "uploadDir", "target/test-uploads");
        fileStorageService.init();
    }

    @Test
    void testStoreFileSuccess() throws IOException {
        MockMultipartFile file = new MockMultipartFile("file", "test.pdf", "application/pdf", "test data".getBytes());
        String fileName = fileStorageService.storeFile(file);
        
        assertNotNull(fileName);
        assertTrue(fileName.endsWith(".pdf"));
    }

    @Test
    void testStoreFileInvalidName() {
        MockMultipartFile file = new MockMultipartFile("file", "../test.pdf", "application/pdf", "test data".getBytes());
        assertThrows(RuntimeException.class, () -> fileStorageService.storeFile(file));
    }
}
