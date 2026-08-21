import { Conversation, Message, UserProfile } from '../types';

const STORAGE_KEYS = {
  USER: 'maryam_user_profile',
  CONVERSATIONS: 'maryam_conversations',
  MESSAGES_PREFIX: 'maryam_msgs_',
  SETTINGS: 'maryam_settings',
};

const DEFAULT_USER: UserProfile = {
  id: 'user_local_' + Math.random().toString(36).substring(2, 8),
  displayName: 'You',
  email: 'user@maryam.app',
  status: 'online',
  bio: '🔒 Protected by Maryam E2EE',
};

const INITIAL_CONVERSATIONS: Conversation[] = [
  {
    id: 'conv_maryam_ai',
    name: 'Maryam AI Assistant',
    isGroup: false,
    participants: ['ai_maryam'],
    unreadCount: 0,
    updatedAt: Date.now(),
    isPinned: true,
    isAiAssistant: true,
    lastMessage: {
      id: 'msg_init_ai',
      conversationId: 'conv_maryam_ai',
      senderId: 'ai_maryam',
      senderName: 'Maryam AI',
      content: 'Salam! I am your Maryam AI Assistant powered by Gemini. How can I help you today?',
      type: 'ai_response',
      timestamp: Date.now() - 3600000,
      isEncrypted: false,
      status: 'read'
    }
  },
  {
    id: 'conv_zainab',
    name: 'Zainab Ahmed',
    isGroup: false,
    participants: ['usr_zainab'],
    unreadCount: 1,
    updatedAt: Date.now() - 1200000,
    isPinned: false,
    lastMessage: {
      id: 'msg_z_1',
      conversationId: 'conv_zainab',
      senderId: 'usr_zainab',
      senderName: 'Zainab',
      content: 'Did you review the end-to-end encryption keys for the project?',
      type: 'text',
      timestamp: Date.now() - 1200000,
      isEncrypted: true,
      status: 'delivered'
    }
  },
  {
    id: 'conv_dev_team',
    name: 'Engineering & Security Group',
    isGroup: true,
    participants: ['usr_tariq', 'usr_omar', 'usr_fatima'],
    unreadCount: 0,
    updatedAt: Date.now() - 7200000,
    isPinned: false,
    lastMessage: {
      id: 'msg_dev_1',
      conversationId: 'conv_dev_team',
      senderId: 'usr_omar',
      senderName: 'Omar',
      content: 'New build passes all security and E2EE checks perfectly 🚀',
      type: 'text',
      timestamp: Date.now() - 7200000,
      isEncrypted: true,
      status: 'read'
    }
  }
];

export class StorageService {
  static getUser(): UserProfile {
    try {
      const data = localStorage.getItem(STORAGE_KEYS.USER);
      if (data) return JSON.parse(data);
    } catch (e) {
      console.error(e);
    }
    this.saveUser(DEFAULT_USER);
    return DEFAULT_USER;
  }

  static saveUser(user: UserProfile) {
    localStorage.setItem(STORAGE_KEYS.USER, JSON.stringify(user));
  }

  static getConversations(): Conversation[] {
    try {
      const data = localStorage.getItem(STORAGE_KEYS.CONVERSATIONS);
      if (data) return JSON.parse(data);
    } catch (e) {
      console.error(e);
    }
    this.saveConversations(INITIAL_CONVERSATIONS);
    return INITIAL_CONVERSATIONS;
  }

  static saveConversations(convs: Conversation[]) {
    localStorage.setItem(STORAGE_KEYS.CONVERSATIONS, JSON.stringify(convs));
  }

  static getMessages(conversationId: string): Message[] {
    try {
      const data = localStorage.getItem(STORAGE_KEYS.MESSAGES_PREFIX + conversationId);
      if (data) return JSON.parse(data);
    } catch (e) {
      console.error(e);
    }

    // Default initial mock message for AI
    if (conversationId === 'conv_maryam_ai') {
      const initial: Message[] = [{
        id: 'msg_init_ai',
        conversationId: 'conv_maryam_ai',
        senderId: 'ai_maryam',
        senderName: 'Maryam AI',
        content: 'Salam! I am your Maryam AI Assistant powered by Gemini. Ask me any question, summarize chats, or draft responses!',
        type: 'ai_response',
        timestamp: Date.now() - 3600000,
        isEncrypted: false,
        status: 'read'
      }];
      this.saveMessages(conversationId, initial);
      return initial;
    }

    return [];
  }

  static saveMessages(conversationId: string, msgs: Message[]) {
    localStorage.setItem(STORAGE_KEYS.MESSAGES_PREFIX + conversationId, JSON.stringify(msgs));
  }
}
