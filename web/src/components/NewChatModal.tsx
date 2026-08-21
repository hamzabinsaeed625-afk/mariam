import React, { useState } from 'react';
import { Conversation } from '../types';
import { X, UserPlus, Users, MessageSquare } from 'lucide-react';

interface NewChatModalProps {
  onAddConversation: (conv: Partial<Conversation>) => void;
  onClose: () => void;
}

export const NewChatModal: React.FC<NewChatModalProps> = ({
  onAddConversation,
  onClose
}) => {
  const [name, setName] = useState('');
  const [isGroup, setIsGroup] = useState(false);
  const [secretKey, setSecretKey] = useState('');

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return;

    onAddConversation({
      id: 'conv_' + Math.random().toString(36).substring(2, 9),
      name: name.trim(),
      isGroup,
      participants: ['usr_' + Math.random().toString(36).substring(2, 6)],
      unreadCount: 0,
      updatedAt: Date.now(),
      encryptionKey: secretKey.trim() || undefined
    });
    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/80 backdrop-blur-sm flex items-center justify-center p-4">
      <div className="w-full max-w-md bg-[#161B22] border border-[#30363D] rounded-3xl overflow-hidden shadow-2xl flex flex-col">
        <div className="px-6 py-4 border-b border-[#30363D] flex items-center justify-between">
          <div className="flex items-center space-x-2">
            <UserPlus className="w-5 h-5 text-cyan-400" />
            <h2 className="font-bold text-lg text-white">Start New Conversation</h2>
          </div>
          <button onClick={onClose} className="p-1.5 text-gray-400 hover:text-white rounded-lg">
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          <div>
            <label className="block text-xs font-semibold text-gray-300 uppercase tracking-wider mb-2">
              Contact / Group Name
            </label>
            <input
              type="text"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="e.g. Fatima Zahra or Project Team"
              className="w-full bg-[#0D1117] border border-[#30363D] rounded-xl px-4 py-2.5 text-sm text-gray-100 focus:outline-none focus:border-cyan-500 transition"
              required
            />
          </div>

          <div className="flex items-center space-x-3 pt-1">
            <label className="flex items-center space-x-2 cursor-pointer text-sm text-gray-300">
              <input
                type="checkbox"
                checked={isGroup}
                onChange={(e) => setIsGroup(e.target.checked)}
                className="w-4 h-4 rounded text-cyan-500 bg-[#0D1117] border-[#30363D] focus:ring-0"
              />
              <span>Group Chat</span>
            </label>
          </div>

          <div>
            <label className="block text-xs font-semibold text-gray-300 uppercase tracking-wider mb-2">
              Custom Shared Encryption Passphrase (Optional)
            </label>
            <input
              type="password"
              value={secretKey}
              onChange={(e) => setSecretKey(e.target.value)}
              placeholder="Leave blank for automatic secure key"
              className="w-full bg-[#0D1117] border border-[#30363D] rounded-xl px-4 py-2.5 text-sm text-gray-100 focus:outline-none focus:border-cyan-500 transition"
            />
          </div>

          <div className="pt-2">
            <button
              type="submit"
              className="w-full py-3 rounded-xl bg-cyan-500 hover:bg-cyan-400 text-black font-bold text-sm transition shadow-lg shadow-cyan-900/30"
            >
              Create Chat
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
