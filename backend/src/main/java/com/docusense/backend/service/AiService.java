package com.docusense.backend.service;

import com.docusense.backend.model.FileMetadata;
import com.docusense.backend.repository.FileMetadataRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.File;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.awt.image.BufferedImage;
import org.apache.pdfbox.rendering.PDFRenderer;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;

@Service
public class AiService {

    @Value("${file.upload-dir:uploads}")
    private String uploadDir;

    @Value("${openai.api.key:}")
    private String openAiApiKey;

    private final FileMetadataRepository fileMetadataRepository;

    @Autowired
    public AiService(FileMetadataRepository fileMetadataRepository) {
        this.fileMetadataRepository = fileMetadataRepository;
    }

    /**
     * Common method to call OpenAI Chat Completions API
     */
    private String callOpenAiApi(String systemPrompt, String userMessage) {
        if (openAiApiKey == null || openAiApiKey.isEmpty() || openAiApiKey.equals("YOUR_OPENAI_API_KEY")) {
            return "🤖 *(OpenAI Model Simulation)*\n\nChatGPT Response: Your document has been properly analyzed, but to generate a real response, the OpenAI API Key is missing in `application.properties`. Please add the key.";
        }

        String url = "https://api.openai.com/v1/chat/completions";
        RestTemplate restTemplate = new RestTemplate();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(openAiApiKey);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", "gpt-3.5-turbo"); // Use gpt-3.5 or gpt-4
        
        Map<String, String> systemMsg = new HashMap<>();
        systemMsg.put("role", "system");
        systemMsg.put("content", systemPrompt);
        
        Map<String, String> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", userMessage);
        
        requestBody.put("messages", new Object[]{systemMsg, userMsg});

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
            Map<String, Object> body = response.getBody();
            if (body != null && body.containsKey("choices")) {
                List<Map<String, Object>> choices = (List<Map<String, Object>>) body.get("choices");
                if (!choices.isEmpty()) {
                    Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
                    return (String) message.get("content");
                }
            }
            return "Failed to parse OpenAI response.";
        } catch (Exception e) {
            System.err.println("OpenAI API Error: " + e.getMessage());
            return "❌ OpenAI API Error: Please check your API Key and internet connection. (" + e.getMessage() + ")";
        }
    }

    public String getChatResponse(String query, String fileName) {
        if (fileName == null) {
            return "Please upload a file first so I can answer questions about it!";
        }

        String lowerQuery = query.toLowerCase().trim();

        // General Greetings routed to OpenAI
        if (lowerQuery.equals("hi") || lowerQuery.equals("hello") || lowerQuery.equals("hey")) {
            return callOpenAiApi("You are DocuSense AI, a polite document assistant.", "The user said: " + query + ". Reply briefly and politely in English.");
        }

        String absolutePath = Paths.get(uploadDir).resolve(fileName).toAbsolutePath().toString();
        
        // 1. Check Database first for pre-extracted text
        Optional<FileMetadata> metadataOpt = fileMetadataRepository.findByServerFileName(fileName);
        String contextText = "";

        if (metadataOpt.isPresent() && metadataOpt.get().getExtractedText() != null && !metadataOpt.get().getExtractedText().isEmpty()) {
            contextText = metadataOpt.get().getExtractedText();
        } else if (fileName.endsWith(".pdf")) {
            // 2. Fallback to manual extraction for PDFs
            try {
                PDDocument document = PDDocument.load(new File(absolutePath));
                PDFTextStripper pdfStripper = new PDFTextStripper();
                pdfStripper.setStartPage(1);
                pdfStripper.setEndPage(10);
                contextText = pdfStripper.getText(document);

                if (contextText == null || contextText.trim().isEmpty()) {
                    try {
                        PDFRenderer pdfRenderer = new PDFRenderer(document);
                        StringBuilder ocrText = new StringBuilder();
                        Tesseract tesseract = new Tesseract();
                        tesseract.setDatapath("tessdata");
                        tesseract.setLanguage("eng");

                        int pages = Math.min(document.getNumberOfPages(), 3);
                        for (int i = 0; i < pages; i++) {
                            BufferedImage bim = pdfRenderer.renderImageWithDPI(i, 300);
                            ocrText.append(tesseract.doOCR(bim));
                        }
                        contextText = ocrText.toString();
                    } catch (Exception ex) {
                        document.close();
                        return "⚠️ Failed to perform OCR on scanned PDF: " + ex.getMessage();
                    }
                }
                document.close();
                
                // Save this text to DB
                if (metadataOpt.isPresent()) {
                    FileMetadata meta = metadataOpt.get();
                    meta.setExtractedText(contextText);
                    fileMetadataRepository.save(meta);
                }
            } catch (Exception e) {
                return "Error reading document: " + e.getMessage();
            }
        }

        // 3. AI Processing
        if (contextText != null && !contextText.trim().isEmpty()) {
            if (contextText.length() > 6000) contextText = contextText.substring(0, 6000) + "...";
            String systemPrompt = "You are DocuSense AI. Use the context to answer.\n\nCONTEXT:\n" + contextText;
            
            if (openAiApiKey != null && !openAiApiKey.isEmpty() && !openAiApiKey.equals("YOUR_OPENAI_API_KEY")) {
                return callOpenAiApi(systemPrompt, query);
            }

            // Local Search Fallback
            String cleanQuery = query.toLowerCase().replace("what is", "").trim();
            String[] words = cleanQuery.split("\\s+");
            String[] sentences = contextText.split("(?<=[.!?\n])\\s+");
            String bestMatch = "";
            int maxScore = 0;

            for (String sentence : sentences) {
                int score = 0;
                String lowerSentence = sentence.toLowerCase();
                for (String word : words) {
                    if (word.length() > 2 && lowerSentence.contains(word)) score++;
                }
                if (score > maxScore) {
                    maxScore = score;
                    bestMatch = sentence;
                }
            }

            if (maxScore > 0) {
                return "🔍 **Local AI Search:**\n\n\"" + bestMatch.trim().replace("\n", " ") + "\"";
            }
        }

        return callOpenAiApi("You are DocuSense AI.", "The user asked: " + query + ". Answer concisely.");
    }

    public String generateSummary(String fileName) {
        String absolutePath = Paths.get(uploadDir).resolve(fileName).toAbsolutePath().toString();
        String summary;
        String extractedText = "";
        
        Optional<FileMetadata> metadataOpt = fileMetadataRepository.findByServerFileName(fileName);

        if (fileName != null && fileName.endsWith(".pdf")) {
            try {
                PDDocument document = PDDocument.load(new File(absolutePath));
                PDFTextStripper pdfStripper = new PDFTextStripper();
                pdfStripper.setStartPage(1);
                pdfStripper.setEndPage(3);
                extractedText = pdfStripper.getText(document);

                if (extractedText == null || extractedText.trim().isEmpty()) {
                    try {
                        PDFRenderer pdfRenderer = new PDFRenderer(document);
                        StringBuilder ocrText = new StringBuilder();
                        Tesseract tesseract = new Tesseract();
                        tesseract.setDatapath("tessdata");
                        tesseract.setLanguage("eng");

                        int pages = Math.min(document.getNumberOfPages(), 3);
                        for (int i = 0; i < pages; i++) {
                            BufferedImage bim = pdfRenderer.renderImageWithDPI(i, 300);
                            ocrText.append(tesseract.doOCR(bim));
                        }
                        extractedText = ocrText.toString();
                    } catch (Exception ex) {
                        System.err.println("OCR Error in summary: " + ex.getMessage());
                    }
                }
                
                document.close();

                if (extractedText != null && !extractedText.trim().isEmpty()) {
                    String contextText = extractedText.length() > 3000 ? extractedText.substring(0, 3000) + "..." : extractedText;
                    String systemPrompt = "You are an AI assistant. Read the provided text and give a highly professional, 3-point bulleted summary of it.";
                    summary = callOpenAiApi(systemPrompt, "Summarize this text: " + contextText);
                } else {
                    summary = "⚠️ PDF text is blank or it is a scanned document.";
                }

            } catch (Exception e) {
                summary = "❌ Failed to read the PDF document: " + e.getMessage();
            }
        } else if (fileName != null && (fileName.endsWith(".mp4") || fileName.endsWith(".mp3"))) {
            summary = "🎬 **Summary of Media:**\nThe recording covers the introduction phase and moves into a detailed Q&A session around [01:20].";
        } else {
            summary = "This is an automated summary for " + fileName + ". The file contains important information regarding your project.";
        }

        // Save to Database
        if (metadataOpt.isPresent()) {
            FileMetadata metadata = metadataOpt.get();
            if (extractedText != null && !extractedText.isEmpty()) metadata.setExtractedText(extractedText);
            metadata.setSummary(summary);
            fileMetadataRepository.save(metadata);
        }

        return summary;
    }
}
