import React, { useState, useRef } from 'react';
import './index.css';

function App() {
  const [messages, setMessages] = useState([
    { id: 1, type: 'bot', text: 'Hello! Upload a document, audio, or video file to get started. You can ask me anything about it!' }
  ]);
  const [inputText, setInputText] = useState('');
  
  // File state
  const [selectedFile, setSelectedFile] = useState(null);
  const [serverFileName, setServerFileName] = useState(''); // Stores the UUID name from backend
  const [fileUrl, setFileUrl] = useState('');
  const [fileType, setFileType] = useState('');
  const [isUploading, setIsUploading] = useState(false);
  const [dragActive, setDragActive] = useState(false);

  const fileInputRef = useRef(null);
  const mediaRef = useRef(null); // Ref for video or audio element

  const handleSendMessage = async (e) => {
    e.preventDefault();
    if (!inputText.trim()) return;

    // Add user message
    const userText = inputText;
    const newUserMsg = { id: Date.now(), type: 'user', text: userText };
    setMessages(prev => [...prev, newUserMsg]);
    setInputText('');

    try {
      const response = await fetch("http://localhost:8080/api/chat/ask", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ 
          query: userText, 
          fileName: serverFileName // Send the saved backend filename
        }),
      });

      const data = await response.json();
      
      if (response.ok) {
        setMessages(prev => [...prev, { id: Date.now() + 1, type: 'bot', text: data.answer }]);
      } else {
        throw new Error(data.message || "Failed to get AI response");
      }
    } catch (error) {
      setMessages(prev => [...prev, { id: Date.now() + 1, type: 'bot', text: `❌ Error: ${error.message}` }]);
    }
  };

  const handleFileChange = (e) => {
    const file = e.target.files[0];
    if (file) {
      processFile(file);
    }
  };

  const handleDrop = (e) => {
    e.preventDefault();
    e.stopPropagation();
    setDragActive(false);
    
    if (e.dataTransfer.files && e.dataTransfer.files[0]) {
      processFile(e.dataTransfer.files[0]);
    }
  };

  const handleDragOver = (e) => {
    e.preventDefault();
    e.stopPropagation();
    if (!dragActive) setDragActive(true);
  };

  const handleDragLeave = (e) => {
    e.preventDefault();
    e.stopPropagation();
    setDragActive(false);
  };

  const processFile = async (file) => {
    setIsUploading(true);
    setSelectedFile(file);
    setServerFileName('');
    
    const type = file.type;
    let computedType = 'document';
    if (type.includes('video')) computedType = 'video';
    else if (type.includes('audio')) computedType = 'audio';
    else if (type.includes('pdf')) computedType = 'pdf';
    setFileType(computedType);

    const url = URL.createObjectURL(file);
    setFileUrl(url);

    const formData = new FormData();
    formData.append("file", file);

    try {
      const response = await fetch("http://localhost:8080/api/files/upload", {
        method: "POST",
        body: formData,
      });

      const data = await response.json();

      if (response.ok) {
        setServerFileName(data.fileName); // Store the actual saved filename
        
        setMessages(prev => [...prev, { 
          id: Date.now(), 
          type: 'bot', 
          text: `✅ Successfully uploaded ${file.name}!` 
        }]);

        // If backend returns a transcription (for audio/video)
        if (data.transcription) {
          setMessages(prev => [...prev, { 
            id: Date.now() + 2, 
            type: 'bot', 
            text: data.transcription
          }]);
        }

        // Fetch Summary immediately after upload for PDFs
        if (computedType === 'pdf' || computedType === 'document') {
          try {
            const sumRes = await fetch("http://localhost:8080/api/chat/summary", {
              method: "POST",
              headers: { "Content-Type": "application/json" },
              body: JSON.stringify({ fileName: data.fileName }), // Use data.fileName here!
            });
            const sumData = await sumRes.json();
            if (sumRes.ok) {
              setMessages(prev => [...prev, { 
                id: Date.now() + 3, 
                type: 'bot', 
                text: sumData.summary 
              }]);
            }
          } catch (sumErr) {
            console.error("Summary fetch error", sumErr);
          }
        }

      } else {
        throw new Error(data.message || "Upload failed");
      }
    } catch (error) {
      setMessages(prev => [...prev, { 
        id: Date.now(), 
        type: 'bot', 
        text: `❌ Failed to upload ${file.name}. Error: ${error.message}` 
      }]);
    } finally {
      setIsUploading(false);
    }
  };

  // Helper to jump to a specific timestamp in the media player
  const jumpToTime = (timeInSeconds) => {
    if (mediaRef.current) {
      mediaRef.current.currentTime = timeInSeconds;
      mediaRef.current.play();
    }
  };

  // Function to render chat text and convert [mm:ss] into clickable buttons
  const renderMessageText = (text) => {
    if (!text) return '';
    
    const timestampRegex = /\[(\d{2}):(\d{2})\]/g;
    const parts = [];
    let lastIndex = 0;
    let match;

    while ((match = timestampRegex.exec(text)) !== null) {
      if (match.index > lastIndex) {
        parts.push(renderTextWithBold(text.substring(lastIndex, match.index)));
      }

      const minutes = parseInt(match[1], 10);
      const seconds = parseInt(match[2], 10);
      const totalSeconds = (minutes * 60) + seconds;

      parts.push(
        <button 
          key={match.index}
          className="timestamp-badge"
          onClick={(e) => {
            e.stopPropagation();
            jumpToTime(totalSeconds);
          }}
          title={`Jump to ${match[0]}`}
        >
          <span>▶</span> {match[0]}
        </button>
      );
      lastIndex = timestampRegex.lastIndex;
    }

    if (lastIndex < text.length) {
      parts.push(renderTextWithBold(text.substring(lastIndex)));
    }

    return <div className="message-content">{parts}</div>;
  };

  // Helper for bold and line breaks
  const renderTextWithBold = (text) => {
    return text.split('\n').map((line, i) => (
      <React.Fragment key={'line'+i}>
        {line.split(/(\*\*.*?\*\*)/g).map((part, j) => {
          if (part.startsWith('**') && part.endsWith('**')) {
            return <strong key={'bold'+j}>{part.slice(2, -2)}</strong>;
          }
          return part;
        })}
        {i !== text.split('\n').length - 1 && <br />}
      </React.Fragment>
    ));
  };

  return (
    <div className="app-container">
      <aside className="chat-sidebar glass-panel">
        <div className="chat-header">
          <h2>DocuSense AI ✨</h2>
        </div>
        
        <div className="chat-messages">
          {messages.map((msg) => (
            <div key={msg.id} className={`message ${msg.type}`}>
              {msg.type === 'bot' ? renderMessageText(msg.text) : msg.text}
            </div>
          ))}
        </div>

        <form className="chat-input-container" onSubmit={handleSendMessage}>
          <input 
            type="text" 
            className="chat-input" 
            placeholder="Ask about your document..." 
            value={inputText}
            onChange={(e) => setInputText(e.target.value)}
          />
          <button type="submit" className="send-btn">Send</button>
        </form>
      </aside>

      <main className="main-content">
        {!selectedFile ? (
          <div 
            className={`upload-section glass-panel ${dragActive ? 'drag-active' : ''}`}
            onDrop={handleDrop}
            onDragOver={handleDragOver}
            onDragLeave={handleDragLeave}
            onClick={() => fileInputRef.current.click()}
          >
            <input 
              type="file" 
              ref={fileInputRef} 
              style={{ display: 'none' }} 
              onChange={handleFileChange}
              accept="video/*,audio/*,application/pdf"
            />
            <div className="upload-icon">☁️</div>
            <h3 className="upload-title">Upload Media or Document</h3>
            <p className="upload-subtitle">Drag & drop PDF, MP3, or MP4 files here, or click to browse.</p>
          </div>
        ) : (
          <div className="upload-section glass-panel" style={{ padding: '20px', flexDirection: 'row', justifyContent: 'space-between', cursor: 'default' }}>
            <div style={{ textAlign: 'left' }}>
              <h3 style={{ margin: 0, fontSize: '1.2rem' }}>{selectedFile.name}</h3>
              <p className="upload-subtitle" style={{ margin: 0 }}>
                {isUploading ? 'Processing...' : `Ready for analysis • ${(selectedFile.size / 1024 / 1024).toFixed(2)} MB`}
              </p>
            </div>
            <button 
              className="send-btn" 
              style={{ background: 'var(--bg-card)', border: '1px solid var(--border-color)' }}
              onClick={(e) => {
                e.stopPropagation();
                setSelectedFile(null);
                setServerFileName('');
                setFileUrl('');
                setFileType('');
              }}
            >
              Clear
            </button>
          </div>
        )}

        <div className="media-viewer glass-panel">
          {!selectedFile ? (
            <p className="placeholder-text">No file selected. Upload a file to view content or play media.</p>
          ) : isUploading ? (
            <div className="loader">Processing {fileType} via AI...</div>
          ) : (
            <div style={{ width: '100%', height: '100%', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
              {fileType === 'video' && (
                <video ref={mediaRef} controls src={fileUrl} style={{ width: '100%', maxHeight: '60vh', borderRadius: '8px' }} />
              )}
              {fileType === 'audio' && (
                <div style={{ width: '80%', padding: '40px', background: 'rgba(0,0,0,0.2)', borderRadius: '12px' }}>
                  <audio ref={mediaRef} controls src={fileUrl} style={{ width: '100%' }} />
                </div>
              )}
              {fileType === 'pdf' && (
                <iframe src={fileUrl} style={{ width: '100%', height: '100%', minHeight: '60vh', border: 'none', borderRadius: '8px' }} title="PDF Preview" />
              )}
              {fileType === 'document' && (
                <div style={{ textAlign: 'center' }}>
                  <div className="upload-icon" style={{ fontSize: '4rem', marginBottom: '10px' }}>📄</div>
                  <h3>Preview not available for this file type</h3>
                  <p className="upload-subtitle">The AI can still process it in the background.</p>
                </div>
              )}
            </div>
          )}
        </div>
      </main>
    </div>
  );
}

export default App;
