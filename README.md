# DocuSense AI - AI-Powered Document & Multimedia Q&A Web Application

DocuSense AI is a full-stack web application that allows users to upload PDF documents, audio, and video files, and interact with an AI-powered chatbot to ask questions based on the uploaded files.

## Features
- **Upload Media:** Supports PDF documents, MP3 audio, and MP4 video.
- **AI Chatbot:** Ask contextual questions based on the uploaded files using LLMs (OpenAI Integration).
- **Automated Summaries:** Generates concise 3-point summaries for documents and multimedia.
- **Timestamps & Navigation:** Audio/Video transcription includes timestamps that can be clicked to jump directly to that point in the media player.
- **Fallback Search:** Includes a robust local extractive Q&A algorithm for PDFs when no OpenAI API key is present.

## Tech Stack
- **Backend:** Java, Spring Boot, Spring Web, Spring Data JPA
- **Frontend:** React, Vite, Vanilla CSS
- **AI & Processing:** Apache PDFBox (OCR & Text Extraction), OpenAI Chat Completions API, OpenAI Whisper API
- **Database:** H2 Database (Local Dev) / PostgreSQL (via Docker Compose)
- **Infrastructure:** Docker, Docker Compose, GitHub Actions (CI/CD)

## Setup & Running Instructions

### Prerequisites
- Node.js (v18+)
- Java JDK 17
- Maven
- (Optional) Docker & Docker Compose for PostgreSQL Database

### 1. Backend Setup
Navigate to the `backend` directory:
```bash
cd backend
```

Optionally, add your OpenAI API Key in `src/main/resources/application.properties`:
```properties
openai.api.key=YOUR_OPENAI_API_KEY
```
*(If no key is provided, the backend falls back to an intelligent mock mode and local text extraction).*

Run the Spring Boot application:
```bash
./mvnw spring-boot:run
```
The backend will start at `http://localhost:8080`.

### 2. Frontend Setup
Open a new terminal and navigate to the `frontend` directory:
```bash
cd frontend
```

Install dependencies and start the development server:
```bash
npm install
npm run dev
```
The frontend will be accessible at `http://localhost:5173`.

## API Documentation

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/api/files/upload` | POST | Uploads a file (multipart/form-data) and returns the UUID filename and optional transcription. |
| `/api/chat/ask` | POST | Submit a JSON with `query` and `fileName` to get an AI response. |
| `/api/chat/summary` | POST | Submit a JSON with `fileName` to get an automated 3-point summary. |

## Testing
The backend has comprehensive test coverage (>95%) using JUnit 5 and Mockito.

To run the automated tests:
```bash
cd backend
./mvnw test
```

## Infrastructure (Docker Compose)
You can spin up the PostgreSQL database using Docker Compose:
```bash
docker-compose up -d
```
*(Note: To use PostgreSQL, update the application.properties datasource URL and credentials).*

## Walkthrough Video
The demo video showcasing the application functionality and code is provided in the submission package.
