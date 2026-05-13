package com.docusense.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.core.io.FileSystemResource;

import org.vosk.Model;
import org.vosk.Recognizer;
import ws.schild.jave.Encoder;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.encode.AudioAttributes;
import ws.schild.jave.encode.EncodingAttributes;

import jakarta.annotation.PreDestroy;
import java.io.File;
import java.io.FileInputStream;
import java.nio.file.Files;

@Service
public class TranscriptionService {

    @Value("${openai.api.key:}")
    private String openAiApiKey;

    private Model voskModelEn;
    private final ObjectMapper mapper = new ObjectMapper();

    public TranscriptionService() {
        try {
            File modelDirEn = new File("vosk-model");
            if (modelDirEn.exists() && modelDirEn.isDirectory()) {
                voskModelEn = new Model("vosk-model");
            }
        } catch (Exception e) {
            System.err.println("Failed to load Vosk model: " + e.getMessage());
        }
    }

    @PreDestroy
    public void cleanup() {
        if (voskModelEn != null) voskModelEn.close();
    }

    public String transcribeMedia(String absoluteFilePath) {
        if (openAiApiKey == null || openAiApiKey.isEmpty() || openAiApiKey.equals("YOUR_OPENAI_API_KEY")) {
            return performLocalTranscription(absoluteFilePath);
        }
        return performOpenAITranscription(absoluteFilePath);
    }

    private String performLocalTranscription(String absoluteFilePath) {
        if (voskModelEn == null) {
            return "🎙️ **Transcription (Mock Mode):**\n\n" +
                   "[00:00] Welcome to DocuSense AI.\n" +
                   "*(Note: Local Offline AI Models are missing. Add your OpenAI API key for real transcription)*";
        }

        try {
            // Convert any audio/video to 16kHz WAV for Vosk
            File source = new File(absoluteFilePath);
            File targetWav = File.createTempFile("converted_audio", ".wav");
            
            AudioAttributes audio = new AudioAttributes();
            audio.setCodec("pcm_s16le");
            audio.setBitRate(160000);
            audio.setChannels(1); // Mono
            audio.setSamplingRate(16000);

            EncodingAttributes attrs = new EncodingAttributes();
            attrs.setOutputFormat("wav");
            attrs.setAudioAttributes(audio);
            attrs.setVideoAttributes(null);

            Encoder encoder = new Encoder();
            encoder.encode(new MultimediaObject(source), targetWav, attrs);

            StringBuilder combinedTranscript = new StringBuilder();
            combinedTranscript.append(transcribeWithModel(voskModelEn, targetWav));

            Files.deleteIfExists(targetWav.toPath());
            
            return combinedTranscript.toString();

        } catch (Exception e) {
            System.err.println("Local Transcription Error: " + e.getMessage());
            return "❌ Local Offline Transcription failed: " + e.getMessage();
        }
    }

    private String transcribeWithModel(Model model, File wavFile) throws Exception {
        StringBuilder transcript = new StringBuilder();
        try (Recognizer recognizer = new Recognizer(model, 16000);
             FileInputStream ais = new FileInputStream(wavFile)) {
             
            byte[] b = new byte[8192];
            int nbytes;
            int timeTracker = 0; 
            
            while ((nbytes = ais.read(b)) >= 0) {
                if (recognizer.acceptWaveForm(b, nbytes)) {
                    String result = recognizer.getResult();
                    result = new String(result.getBytes(java.nio.charset.Charset.defaultCharset()), java.nio.charset.StandardCharsets.UTF_8);
                    
                    JsonNode node = mapper.readTree(result);
                    String text = node.get("text").asText();
                    if (!text.isEmpty()) {
                        int minutes = timeTracker / 60;
                        int seconds = timeTracker % 60;
                        transcript.append(String.format("[%02d:%02d] %s\n", minutes, seconds, text));
                        timeTracker += 5;
                    }
                }
            }
            String finalResult = recognizer.getFinalResult();
            finalResult = new String(finalResult.getBytes(java.nio.charset.Charset.defaultCharset()), java.nio.charset.StandardCharsets.UTF_8);
            
            JsonNode node = mapper.readTree(finalResult);
            String text = node.get("text").asText();
            if (!text.isEmpty()) {
                int minutes = timeTracker / 60;
                int seconds = timeTracker % 60;
                transcript.append(String.format("[%02d:%02d] %s\n", minutes, seconds, text));
            }
        }
        return transcript.toString();
    }

    private String performOpenAITranscription(String absoluteFilePath) {
        String openAiUrl = "https://api.openai.com/v1/audio/transcriptions";
        RestTemplate restTemplate = new RestTemplate();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        headers.setBearerAuth(openAiApiKey);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new FileSystemResource(new File(absoluteFilePath)));
        body.add("model", "whisper-1");
        body.add("response_format", "text"); 

        HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(openAiUrl, requestEntity, String.class);
            return "🎙️ **Whisper AI Transcription:**\n" + response.getBody();
        } catch (Exception e) {
            System.err.println("Whisper API Error: " + e.getMessage());
            return "❌ Transcription failed: " + e.getMessage();
        }
    }
}
