export interface UserProfile {
  id: string;
  displayName: string;
  email: string;
  avatarUrl?: string;
  bio?: string;
  status: 'online' | 'offline' | 'away';
  lastSeen?: string;
  publicKey?: string;
}

export type MessageType = 'text' | 'image' | 'voice' | 'file' | 'system' | 'ai_response';

export interface Message {
  id: string;
  conversationId: string;
  senderId: string;
  senderName: string;
  content: string;
  type: MessageType;
  timestamp: number;
  mediaUrl?: string;
  isEncrypted: boolean;
  status: 'sending' | 'sent' | 'delivered' | 'read';
  replyToId?: string;
  ephemeralSeconds?: number;
  groundingSources?: Array<{ title: string; url: string }>;
}

export interface Conversation {
  id: string;
  name: string;
  avatarUrl?: string;
  isGroup: boolean;
  participants: string[];
  lastMessage?: Message;
  unreadCount: number;
  updatedAt: number;
  isPinned?: boolean;
  isAiAssistant?: boolean;
  encryptionKey?: string;
}

export interface CallState {
  isActive: boolean;
  callType: 'audio' | 'video';
  status: 'incoming' | 'outgoing' | 'connected' | 'ended';
  remoteUserId: string;
  remoteUserName: string;
  remoteAvatar?: string;
  isMuted: boolean;
  isVideoOff: boolean;
  durationSeconds: number;
}
