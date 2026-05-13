package com.docusense.backend.controller;

import com.docusense.backend.model.FileMetadata;
import com.docusense.backend.repository.FileMetadataRepository;
import com.docusense.backend.service.FileStorageService;
import com.docusense.backend.service.TranscriptionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/files")
public class FileUploadController {

    private final FileStorageService fileStorageService;
    private final TranscriptionService transcriptionService;
    private final FileMetadataRepository fileMetadataRepository;

    @Value("${file.upload-dir:uploads}")
    private String uploadDir;

    @Autowired
    public FileUploadController(FileStorageService fileStorageService, 
                                TranscriptionService transcriptionService,
                                FileMetadataRepository fileMetadataRepository) {
        this.fileStorageService = fileStorageService;
        this.transcriptionService = transcriptionService;
        this.fileMetadataRepository = fileMetadataRepository;
    }

    @PostMapping("/upload")
    public ResponseEntity<Map<String, String>> uploadFile(@RequestParam("file") MultipartFile file) {
        String fileName = fileStorageService.storeFile(file);

        FileMetadata metadata = new FileMetadata();
        metadata.setOriginalName(file.getOriginalFilename());
        metadata.setServerFileName(fileName);
        metadata.setFileType(file.getContentType());

        Map<String, String> response = new HashMap<>();
        response.put("message", "File uploaded successfully!");
        response.put("fileName", fileName);
        response.put("originalName", file.getOriginalFilename());
        response.put("fileType", file.getContentType());
        response.put("size", String.valueOf(file.getSize()));

        // Process Transcription for Video and Audio files
        String contentType = file.getContentType();
        if (contentType != null && (contentType.startsWith("audio/") || contentType.startsWith("video/"))) {
            String absolutePath = Paths.get(uploadDir).resolve(fileName).toAbsolutePath().toString();
            String transcription = transcriptionService.transcribeMedia(absolutePath);
            metadata.setExtractedText(transcription);
            response.put("transcription", transcription);
        }
        
        fileMetadataRepository.save(metadata);
        
        return ResponseEntity.ok(response);
    }
}
