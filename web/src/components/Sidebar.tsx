import React, { useState } from 'react';
import { Conversation, UserProfile } from '../types';
import { 
  Search, 
  Settings, 
  Plus, 
  Bot, 
  Users, 
  Lock, 
  Phone, 
  Video, 
  ShieldCheck,
  Sparkles
} from 'lucide-react';

interface SidebarProps {
  conversations: Conversation[];
  activeConversationId: string | null;
  onSelectConversation: (id: string) => void;
  onOpenSettings: () => void;
  onOpenNewChat: () => void;
  user: UserProfile;
}

export const Sidebar: React.FC<SidebarProps> = ({
  conversations,
  activeConversationId,
  onSelectConversation,
  onOpenSettings,
  onOpenNewChat,
  user
}) => {
  const [searchQuery, setSearchQuery] = useState('');

  const filteredConversations = conversations.filter(c => 
    c.name.toLowerCase().includes(searchQuery.toLowerCase())
  );

  return (
    <div className="w-full md:w-80 lg:w-96 flex flex-col h-full bg-[#161B22] border-r border-[#30363D] select-none">
      {/* Top Header */}
      <div className="p-4 border-b border-[#30363D] flex items-center justify-between">
        <div className="flex items-center space-x-3">
          {/* Maryam Brand M Logo */}
          <div className="w-9 h-9 rounded-xl bg-[#0D1117] border border-cyan-500/40 flex items-center justify-center p-1.5 shadow-md shadow-cyan-950/20">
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
          <div>
            <div className="flex items-center space-x-1.5">
              <h1 className="font-bold text-lg text-white tracking-wide">Maryam</h1>
              <span className="text-[10px] uppercase font-semibold bg-cyan-500/10 text-cyan-400 border border-cyan-500/20 px-1.5 py-0.5 rounded">
                E2EE
              </span>
            </div>
            <p className="text-xs text-gray-400">Private & Encrypted</p>
          </div>
        </div>

        <div className="flex items-center space-x-1">
          <button 
            onClick={onOpenNewChat}
            className="p-2 rounded-lg text-gray-300 hover:text-cyan-400 hover:bg-[#1F242C] transition"
            title="Start New Chat"
          >
            <Plus className="w-5 h-5" />
          </button>
          <button 
            onClick={onOpenSettings}
            className="p-2 rounded-lg text-gray-300 hover:text-cyan-400 hover:bg-[#1F242C] transition"
            title="Settings"
          >
            <Settings className="w-5 h-5" />
          </button>
        </div>
      </div>

      {/* Search Bar */}
      <div className="px-4 py-3">
        <div className="relative">
          <Search className="w-4 h-4 text-gray-400 absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            placeholder="Search conversations..."
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            className="w-full bg-[#0D1117] border border-[#30363D] rounded-xl pl-9 pr-3 py-2 text-sm text-gray-200 placeholder-gray-500 focus:outline-none focus:border-cyan-500/60 transition"
          />
        </div>
      </div>

      {/* AI Assistant Quick Banner */}
      <div className="px-4 py-1">
        <button
          onClick={() => onSelectConversation('conv_maryam_ai')}
          className="w-full p-2.5 rounded-xl bg-gradient-to-r from-cyan-950/40 to-emerald-950/40 border border-cyan-500/30 flex items-center justify-between hover:border-cyan-400/60 transition group text-left"
        >
          <div className="flex items-center space-x-2.5">
            <div className="w-8 h-8 rounded-lg bg-cyan-500/20 text-cyan-300 flex items-center justify-center">
              <Sparkles className="w-4 h-4" />
            </div>
            <div>
              <div className="text-xs font-semibold text-cyan-200 flex items-center space-x-1">
                <span>Maryam AI</span>
                <span className="w-1.5 h-1.5 rounded-full bg-emerald-400 animate-pulse"></span>
              </div>
              <p className="text-[11px] text-gray-400">Gemini Assistant & Research</p>
            </div>
          </div>
          <span className="text-[10px] text-cyan-400 font-medium px-2 py-0.5 rounded bg-cyan-500/10">Ask AI</span>
        </button>
      </div>

      {/* Conversations List */}
      <div className="flex-1 overflow-y-auto px-2 py-2 space-y-1">
        {filteredConversations.map((conv) => {
          const isActive = conv.id === activeConversationId;
          const isAI = conv.isAiAssistant;

          return (
            <button
              key={conv.id}
              onClick={() => onSelectConversation(conv.id)}
              className={`w-full p-3 rounded-xl flex items-center space-x-3 text-left transition ${
                isActive 
                  ? 'bg-cyan-950/30 border border-cyan-500/30' 
                  : 'hover:bg-[#1F242C] border border-transparent'
              }`}
            >
              {/* Avatar */}
              <div className="relative flex-shrink-0">
                <div className={`w-11 h-11 rounded-xl flex items-center justify-center font-bold text-sm ${
                  isAI 
                    ? 'bg-gradient-to-br from-cyan-500 to-emerald-500 text-black' 
                    : conv.isGroup 
                    ? 'bg-purple-900/60 text-purple-200 border border-purple-500/30' 
                    : 'bg-[#262C36] text-cyan-300 border border-[#30363D]'
                }`}>
                  {isAI ? <Bot className="w-5 h-5" /> : conv.isGroup ? <Users className="w-5 h-5" /> : conv.name.slice(0, 2).toUpperCase()}
                </div>
                {!isAI && !conv.isGroup && (
                  <span className="absolute bottom-0 right-0 w-3 h-3 rounded-full bg-emerald-500 border-2 border-[#161B22]"></span>
                )}
              </div>

              {/* Info */}
              <div className="flex-1 min-w-0">
                <div className="flex items-center justify-between mb-0.5">
                  <h3 className={`text-sm font-semibold truncate ${isActive ? 'text-cyan-300' : 'text-gray-200'}`}>
                    {conv.name}
                  </h3>
                  {conv.lastMessage && (
                    <span className="text-[11px] text-gray-500 flex-shrink-0">
                      {new Date(conv.lastMessage.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                    </span>
                  )}
                </div>
                <div className="flex items-center justify-between text-xs text-gray-400">
                  <p className="truncate pr-2">
                    {conv.lastMessage?.content || 'No messages yet'}
                  </p>
                  {conv.unreadCount > 0 && (
                    <span className="w-5 h-5 rounded-full bg-cyan-500 text-black font-bold text-[10px] flex items-center justify-center flex-shrink-0">
                      {conv.unreadCount}
                    </span>
                  )}
                </div>
              </div>
            </button>
          );
        })}
      </div>

      {/* User Status Bar */}
      <div className="p-3 bg-[#0D1117] border-t border-[#30363D] flex items-center justify-between">
        <div className="flex items-center space-x-2.5 min-w-0">
          <div className="w-8 h-8 rounded-lg bg-emerald-500/20 text-emerald-300 border border-emerald-500/30 flex items-center justify-center font-bold text-xs">
            {user.displayName.slice(0, 1).toUpperCase()}
          </div>
          <div className="min-w-0">
            <div className="text-xs font-semibold text-gray-200 truncate">{user.displayName}</div>
            <div className="text-[11px] text-emerald-400 flex items-center space-x-1">
              <span className="w-1.5 h-1.5 rounded-full bg-emerald-400"></span>
              <span>Online • Encrypted</span>
            </div>
          </div>
        </div>

        <div className="flex items-center space-x-1 text-gray-400">
          <ShieldCheck className="w-4 h-4 text-cyan-400" title="E2EE Active" />
        </div>
      </div>
    </div>
  );
};
