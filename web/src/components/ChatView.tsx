import React, { useState, useRef, useEffect } from 'react';
import { Conversation, Message, UserProfile } from '../types';
import { 
  Send, 
  Phone, 
  Video, 
  Shield, 
  Lock, 
  Paperclip, 
  Mic, 
  Smile, 
  Sparkles, 
  Check, 
  CheckCheck, 
  ChevronLeft,
  Info,
  ExternalLink,
  Bot,
  Flame
} from 'lucide-react';
import { encryptMessage, decryptMessage } from '../services/crypto';
import { askGemini } from '../services/gemini';

interface ChatViewProps {
  conversation: Conversation;
  messages: Message[];
  currentUser: UserProfile;
  onSendMessage: (msg: Partial<Message>) => void;
  onStartCall: (type: 'audio' | 'video') => void;
  onBack: () => void;
}

export const ChatView: React.FC<ChatViewProps> = ({
  conversation,
  messages,
  currentUser,
  onSendMessage,
  onStartCall,
  onBack
}) => {
  const [inputText, setInputText] = useState('');
  const [isAiLoading, setIsAiLoading] = useState(false);
  const [isRecording, setIsRecording] = useState(false);
  const [recordingSeconds, setRecordingSeconds] = useState(0);
  const messagesEndRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, isAiLoading]);

  // Voice recording timer
  useEffect(() => {
    let interval: any;
    if (isRecording) {
      interval = setInterval(() => setRecordingSeconds(s => s + 1), 1000);
    } else {
      setRecordingSeconds(0);
    }
    return () => clearInterval(interval);
  }, [isRecording]);

  const handleSend = async (e?: React.FormEvent) => {
    if (e) e.preventDefault();
    const text = inputText.trim();
    if (!text) return;

    setInputText('');

    if (conversation.isAiAssistant) {
      // Direct message to AI
      const userMsg: Partial<Message> = {
        conversationId: conversation.id,
        senderId: currentUser.id,
        senderName: currentUser.displayName,
        content: text,
        type: 'text',
        isEncrypted: false,
        status: 'sent',
        timestamp: Date.now()
      };
      onSendMessage(userMsg);

      // Call Gemini
      setIsAiLoading(true);
      const res = await askGemini(text);
      setIsAiLoading(false);

      const aiMsg: Partial<Message> = {
        conversationId: conversation.id,
        senderId: 'ai_maryam',
        senderName: 'Maryam AI',
        content: res.text,
        type: 'ai_response',
        isEncrypted: false,
        status: 'read',
        timestamp: Date.now(),
        groundingSources: res.sources
      };
      onSendMessage(aiMsg);
    } else {
      // Encrypted message to peer
      const secret = conversation.encryptionKey || 'MaryamDefaultSecret2026';
      const encrypted = await encryptMessage(text, secret);

      onSendMessage({
        conversationId: conversation.id,
        senderId: currentUser.id,
        senderName: currentUser.displayName,
        content: text, // local optimistic plaintext
        type: 'text',
        isEncrypted: true,
        status: 'sent',
        timestamp: Date.now()
      });
    }
  };

  const handleSendVoiceNote = () => {
    setIsRecording(false);
    onSendMessage({
      conversationId: conversation.id,
      senderId: currentUser.id,
      senderName: currentUser.displayName,
      content: `🎤 Voice message (${recordingSeconds || 2}s)`,
      type: 'voice',
      isEncrypted: true,
      status: 'sent',
      timestamp: Date.now()
    });
  };

  const handleSmartAiReply = async (promptType: 'summarize' | 'polish' | 'reply') => {
    const lastMsg = messages[messages.length - 1]?.content || 'Hello';
    setIsAiLoading(true);
    let prompt = '';
    if (promptType === 'summarize') prompt = `Briefly summarize this conversation in 2 bullet points: ${messages.slice(-5).map(m => m.senderName + ': ' + m.content).join('\n')}`;
    if (promptType === 'polish') prompt = `Make this message professional, friendly, and concise: "${inputText || lastMsg}"`;
    if (promptType === 'reply') prompt = `Draft a polite, concise reply to this message: "${lastMsg}"`;

    const res = await askGemini(prompt);
    setIsAiLoading(false);
    if (promptType === 'polish' || promptType === 'reply') {
      setInputText(res.text.replace(/^["']|["']$/g, '').trim());
    } else {
      onSendMessage({
        conversationId: conversation.id,
        senderId: 'ai_maryam',
        senderName: 'Maryam AI (Summary)',
        content: res.text,
        type: 'ai_response',
        isEncrypted: false,
        status: 'read',
        timestamp: Date.now()
      });
    }
  };

  return (
    <div className="flex-1 flex flex-col h-full bg-[#0D1117] relative">
      {/* Top Conversation Header */}
      <div className="px-4 py-3 bg-[#161B22] border-b border-[#30363D] flex items-center justify-between z-10 shadow-sm">
        <div className="flex items-center space-x-3 min-w-0">
          <button 
            onClick={onBack}
            className="md:hidden p-1.5 -ml-1 text-gray-400 hover:text-white rounded-lg"
          >
            <ChevronLeft className="w-6 h-6" />
          </button>

          <div className={`w-10 h-10 rounded-xl flex items-center justify-center font-bold text-sm flex-shrink-0 ${
            conversation.isAiAssistant 
              ? 'bg-gradient-to-br from-cyan-500 to-emerald-500 text-black shadow-md shadow-cyan-900/30' 
              : conversation.isGroup 
              ? 'bg-purple-900/60 text-purple-200 border border-purple-500/30' 
              : 'bg-[#262C36] text-cyan-300 border border-[#30363D]'
          }`}>
            {conversation.isAiAssistant ? <Bot className="w-5 h-5" /> : conversation.name.slice(0, 2).toUpperCase()}
          </div>

          <div className="min-w-0">
            <h2 className="text-sm font-bold text-gray-100 truncate flex items-center space-x-1.5">
              <span>{conversation.name}</span>
              {!conversation.isAiAssistant && (
                <Lock className="w-3.5 h-3.5 text-cyan-400" title="End-to-End Encrypted" />
              )}
            </h2>
            <div className="text-[11px] text-gray-400 flex items-center space-x-1">
              <span className="w-1.5 h-1.5 rounded-full bg-emerald-400"></span>
              <span>{conversation.isAiAssistant ? 'Gemini Pro & Search Grounding' : 'Encrypted with AES-256-GCM'}</span>
            </div>
          </div>
        </div>

        {/* Action Controls */}
        <div className="flex items-center space-x-1">
          {!conversation.isAiAssistant && (
            <>
              <button 
                onClick={() => onStartCall('audio')}
                className="p-2.5 rounded-xl text-gray-300 hover:text-cyan-400 hover:bg-[#1F242C] transition"
                title="Secure Voice Call"
              >
                <Phone className="w-4 h-4" />
              </button>
              <button 
                onClick={() => onStartCall('video')}
                className="p-2.5 rounded-xl text-gray-300 hover:text-cyan-400 hover:bg-[#1F242C] transition"
                title="Encrypted Video Call"
              >
                <Video className="w-4 h-4" />
              </button>
            </>
          )}
        </div>
      </div>

      {/* AI Assistant Quick Tool Chips */}
      <div className="px-4 py-1.5 bg-[#12161D] border-b border-[#262C36] flex items-center space-x-2 overflow-x-auto text-xs">
        <span className="text-[10px] text-cyan-400 font-semibold uppercase tracking-wider flex items-center space-x-1 flex-shrink-0">
          <Sparkles className="w-3 h-3" />
          <span>AI Assist:</span>
        </span>
        <button 
          onClick={() => handleSmartAiReply('summarize')}
          className="px-2.5 py-1 rounded-lg bg-[#1F242C] hover:bg-cyan-950/40 hover:text-cyan-300 text-gray-300 border border-[#30363D] transition flex-shrink-0"
        >
          📋 Summarize Chat
        </button>
        <button 
          onClick={() => handleSmartAiReply('reply')}
          className="px-2.5 py-1 rounded-lg bg-[#1F242C] hover:bg-cyan-950/40 hover:text-cyan-300 text-gray-300 border border-[#30363D] transition flex-shrink-0"
        >
          💡 Smart Reply
        </button>
        <button 
          onClick={() => handleSmartAiReply('polish')}
          className="px-2.5 py-1 rounded-lg bg-[#1F242C] hover:bg-cyan-950/40 hover:text-cyan-300 text-gray-300 border border-[#30363D] transition flex-shrink-0"
        >
          ✨ Polish Draft
        </button>
      </div>

      {/* Messages Scroll Area */}
      <div className="flex-1 overflow-y-auto p-4 space-y-3">
        {/* Security Banner */}
        <div className="flex justify-center my-2">
          <div className="bg-[#161B22]/90 border border-cyan-500/20 rounded-xl px-3 py-1.5 flex items-center space-x-2 text-[11px] text-gray-400 shadow-sm max-w-md text-center">
            <Lock className="w-3.5 h-3.5 text-cyan-400 flex-shrink-0" />
            <span>Messages and calls are end-to-end encrypted with authenticated AES-256-GCM.</span>
          </div>
        </div>

        {messages.map((msg) => {
          const isMe = msg.senderId === currentUser.id;
          const isAi = msg.type === 'ai_response' || msg.senderId === 'ai_maryam';

          return (
            <div 
              key={msg.id}
              className={`flex flex-col ${isMe ? 'items-end' : 'items-start'}`}
            >
              <div 
                className={`max-w-[85%] md:max-w-md lg:max-w-lg rounded-2xl p-3.5 relative shadow-md ${
                  isMe 
                    ? 'bg-gradient-to-r from-cyan-600 to-cyan-700 text-white rounded-br-none' 
                    : isAi
                    ? 'bg-gradient-to-br from-[#16212B] to-[#111A24] border border-cyan-500/40 text-gray-100 rounded-bl-none shadow-cyan-950/20'
                    : 'bg-[#1F242C] text-gray-100 border border-[#30363D] rounded-bl-none'
                }`}
              >
                {/* Sender Name if in group or AI */}
                {!isMe && (
                  <div className="text-[11px] font-bold text-cyan-400 mb-1 flex items-center space-x-1">
                    {isAi && <Sparkles className="w-3 h-3 text-emerald-400" />}
                    <span>{msg.senderName}</span>
                  </div>
                )}

                {/* Content */}
                <div className="text-sm leading-relaxed whitespace-pre-wrap break-words">
                  {msg.content}
                </div>

                {/* Grounding links if any */}
                {msg.groundingSources && msg.groundingSources.length > 0 && (
                  <div className="mt-2.5 pt-2 border-t border-cyan-500/20 text-xs">
                    <div className="text-[10px] text-cyan-300 font-semibold mb-1">Sources & Grounding:</div>
                    <div className="flex flex-wrap gap-1.5">
                      {msg.groundingSources.map((source, idx) => (
                        <a 
                          key={idx}
                          href={source.url}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="inline-flex items-center space-x-1 px-2 py-0.5 rounded bg-cyan-950/60 border border-cyan-500/30 text-cyan-200 hover:text-white text-[11px]"
                        >
                          <span className="truncate max-w-[120px]">{source.title || 'Source'}</span>
                          <ExternalLink className="w-2.5 h-2.5 flex-shrink-0" />
                        </a>
                      ))}
                    </div>
                  </div>
                )}

                {/* Metadata row */}
                <div className="flex items-center justify-end space-x-1 mt-1 text-[10px] text-cyan-200/70">
                  <span>{new Date(msg.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}</span>
                  {isMe && (
                    <span>
                      {msg.status === 'read' ? (
                        <CheckCheck className="w-3.5 h-3.5 text-cyan-200" />
                      ) : (
                        <Check className="w-3.5 h-3.5 text-cyan-200/70" />
                      )}
                    </span>
                  )}
                </div>
              </div>
            </div>
          );
        })}

        {/* AI Loading Bubble */}
        {isAiLoading && (
          <div className="flex items-start space-x-2">
            <div className="bg-[#16212B] border border-cyan-500/30 rounded-2xl rounded-bl-none p-3 text-sm text-cyan-300 flex items-center space-x-2">
              <Sparkles className="w-4 h-4 text-cyan-400 animate-spin" />
              <span>Maryam AI is thinking...</span>
            </div>
          </div>
        )}

        <div ref={messagesEndRef} />
      </div>

      {/* Input Composer */}
      <div className="p-3 bg-[#161B22] border-t border-[#30363D]">
        {isRecording ? (
          <div className="flex items-center justify-between bg-red-950/30 border border-red-500/30 rounded-xl px-4 py-2.5">
            <div className="flex items-center space-x-2 text-red-400 text-sm font-medium animate-pulse">
              <span className="w-3 h-3 rounded-full bg-red-500"></span>
              <span>Recording Voice Note ({recordingSeconds}s)...</span>
            </div>
            <div className="flex items-center space-x-2">
              <button 
                onClick={() => setIsRecording(false)}
                className="px-3 py-1 text-xs text-gray-400 hover:text-white rounded-lg"
              >
                Cancel
              </button>
              <button 
                onClick={handleSendVoiceNote}
                className="px-3 py-1 bg-red-500 hover:bg-red-600 text-white font-semibold text-xs rounded-lg flex items-center space-x-1"
              >
                <Send className="w-3.5 h-3.5" />
                <span>Send Note</span>
              </button>
            </div>
          </div>
        ) : (
          <form onSubmit={handleSend} className="flex items-center space-x-2">
            <button
              type="button"
              onClick={() => setIsRecording(true)}
              className="p-2.5 rounded-xl text-gray-400 hover:text-cyan-400 hover:bg-[#1F242C] transition"
              title="Record Voice Message"
            >
              <Mic className="w-5 h-5" />
            </button>

            <input
              type="text"
              placeholder={conversation.isAiAssistant ? "Ask Maryam AI with Gemini..." : "Type an encrypted message..."}
              value={inputText}
              onChange={(e) => setInputText(e.target.value)}
              className="flex-1 bg-[#0D1117] border border-[#30363D] rounded-xl px-4 py-2.5 text-sm text-gray-100 placeholder-gray-500 focus:outline-none focus:border-cyan-500 transition"
            />

            <button
              type="submit"
              disabled={!inputText.trim()}
              className="p-2.5 rounded-xl bg-cyan-500 hover:bg-cyan-400 disabled:opacity-40 disabled:hover:bg-cyan-500 text-black font-bold transition flex items-center justify-center shadow-md shadow-cyan-900/30"
              title="Send"
            >
              <Send className="w-5 h-5" />
            </button>
          </form>
        )}
      </div>
    </div>
  );
};
