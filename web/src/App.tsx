import React, { useState, useEffect } from 'react';
import { Conversation, Message, UserProfile, CallState } from './types';
import { StorageService } from './services/storage';
import { Sidebar } from './components/Sidebar';
import { ChatView } from './components/ChatView';
import { CallModal } from './components/CallModal';
import { SettingsModal } from './components/SettingsModal';
import { NewChatModal } from './components/NewChatModal';
import { Shield, Sparkles, MessageSquare } from 'lucide-react';

export const App: React.FC = () => {
  const [user, setUser] = useState<UserProfile>(() => StorageService.getUser());
  const [conversations, setConversations] = useState<Conversation[]>(() => StorageService.getConversations());
  const [activeConversationId, setActiveConversationId] = useState<string | null>('conv_maryam_ai');
  const [messages, setMessages] = useState<Message[]>([]);

  // Modals
  const [isSettingsOpen, setIsSettingsOpen] = useState(false);
  const [isNewChatOpen, setIsNewChatOpen] = useState(false);
  const [callState, setCallState] = useState<CallState | null>(null);

  // Load messages when active conversation changes
  useEffect(() => {
    if (activeConversationId) {
      const msgs = StorageService.getMessages(activeConversationId);
      setMessages(msgs);

      // Mark unread as 0
      setConversations(prev => {
        const updated = prev.map(c => c.id === activeConversationId ? { ...c, unreadCount: 0 } : c);
        StorageService.saveConversations(updated);
        return updated;
      });
    }
  }, [activeConversationId]);

  const activeConversation = conversations.find(c => c.id === activeConversationId) || null;

  const handleSendMessage = (msgData: Partial<Message>) => {
    if (!activeConversationId) return;

    const newMsg: Message = {
      id: 'msg_' + Date.now() + '_' + Math.random().toString(36).substring(2, 6),
      conversationId: activeConversationId,
      senderId: user.id,
      senderName: user.displayName,
      content: '',
      type: 'text',
      timestamp: Date.now(),
      isEncrypted: true,
      status: 'sent',
      ...msgData
    };

    const updated = [...messages, newMsg];
    setMessages(updated);
    StorageService.saveMessages(activeConversationId, updated);

    // Update conversation last message
    setConversations(prev => {
      const next = prev.map(c => {
        if (c.id === activeConversationId) {
          return {
            ...c,
            lastMessage: newMsg,
            updatedAt: Date.now()
          };
        }
        return c;
      });
      StorageService.saveConversations(next);
      return next;
    });
  };

  const handleAddConversation = (newConvData: Partial<Conversation>) => {
    const newConv: Conversation = {
      id: 'conv_' + Date.now(),
      name: 'New Chat',
      isGroup: false,
      participants: [],
      unreadCount: 0,
      updatedAt: Date.now(),
      ...newConvData
    };

    const updated = [newConv, ...conversations];
    setConversations(updated);
    StorageService.saveConversations(updated);
    setActiveConversationId(newConv.id);
  };

  const handleStartCall = (type: 'audio' | 'video') => {
    if (!activeConversation) return;
    setCallState({
      isActive: true,
      callType: type,
      status: 'connected',
      remoteUserId: activeConversation.participants[0] || 'remote_peer',
      remoteUserName: activeConversation.name,
      isMuted: false,
      isVideoOff: type === 'audio',
      durationSeconds: 0
    });
  };

  const handleEndCall = () => {
    setCallState(null);
  };

  return (
    <div className="flex h-screen w-screen bg-[#0D1117] text-gray-100 overflow-hidden font-sans select-none">
      {/* Desktop split pane / Mobile conditional display */}
      <div className={`h-full ${activeConversation ? 'hidden md:flex' : 'flex'} w-full md:w-auto`}>
        <Sidebar
          conversations={conversations}
          activeConversationId={activeConversationId}
          onSelectConversation={(id) => setActiveConversationId(id)}
          onOpenSettings={() => setIsSettingsOpen(true)}
          onOpenNewChat={() => setIsNewChatOpen(true)}
          user={user}
        />
      </div>

      <div className={`flex-1 h-full ${!activeConversation ? 'hidden md:flex' : 'flex'} flex-col bg-[#0D1117]`}>
        {activeConversation ? (
          <ChatView
            conversation={activeConversation}
            messages={messages}
            currentUser={user}
            onSendMessage={handleSendMessage}
            onStartCall={handleStartCall}
            onBack={() => setActiveConversationId(null)}
          />
        ) : (
          <div className="flex-1 flex flex-col items-center justify-center p-8 text-center bg-[#0D1117]">
            <div className="w-16 h-16 rounded-3xl bg-[#161B22] border border-cyan-500/30 flex items-center justify-center p-3 mb-4 shadow-xl shadow-cyan-950/20">
              <svg viewBox="0 0 100 100" className="w-full h-full">
                <path 
                  d="M24 76V24L50 50L76 24V76" 
                  stroke="#00E5FF" 
                  strokeWidth="12" 
                  strokeLinecap="round" 
                  strokeLinejoin="round" 
                  fill="none"
                />
                <circle cx="50" cy="50" r="5" fill="#10B981" />
              </svg>
            </div>
            <h2 className="text-xl font-bold text-white mb-2">Welcome to Maryam</h2>
            <p className="text-sm text-gray-400 max-w-sm mb-6">
              Select a conversation to start chatting with authenticated AES-256-GCM encryption or consult Maryam AI.
            </p>
            <button
              onClick={() => setIsNewChatOpen(true)}
              className="px-5 py-2.5 rounded-xl bg-cyan-500 hover:bg-cyan-400 text-black font-bold text-sm transition shadow-lg shadow-cyan-900/30 flex items-center space-x-2"
            >
              <MessageSquare className="w-4 h-4" />
              <span>Start New Chat</span>
            </button>
          </div>
        )}
      </div>

      {/* Modals */}
      {isSettingsOpen && (
        <SettingsModal
          user={user}
          onSaveUser={(u) => {
            setUser(u);
            StorageService.saveUser(u);
          }}
          onClose={() => setIsSettingsOpen(false)}
        />
      )}

      {isNewChatOpen && (
        <NewChatModal
          onAddConversation={handleAddConversation}
          onClose={() => setIsNewChatOpen(false)}
        />
      )}

      {callState && (
        <CallModal
          callState={callState}
          onEndCall={handleEndCall}
        />
      )}
    </div>
  );
};
