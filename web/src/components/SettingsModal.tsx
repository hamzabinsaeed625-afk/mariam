import React, { useState } from 'react';
import { UserProfile } from '../types';
import { 
  X, 
  Shield, 
  Key, 
  Sparkles, 
  User, 
  Lock, 
  Database, 
  Check,
  Smartphone
} from 'lucide-react';

interface SettingsModalProps {
  user: UserProfile;
  onSaveUser: (u: UserProfile) => void;
  onClose: () => void;
}

export const SettingsModal: React.FC<SettingsModalProps> = ({
  user,
  onSaveUser,
  onClose
}) => {
  const [displayName, setDisplayName] = useState(user.displayName);
  const [bio, setBio] = useState(user.bio || '');
  const [geminiKey, setGeminiKey] = useState(localStorage.getItem('maryam_gemini_key') || '');
  const [saved, setSaved] = useState(false);

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    onSaveUser({
      ...user,
      displayName,
      bio
    });

    if (geminiKey.trim()) {
      localStorage.setItem('maryam_gemini_key', geminiKey.trim());
    } else {
      localStorage.removeItem('maryam_gemini_key');
    }

    setSaved(true);
    setTimeout(() => {
      setSaved(false);
      onClose();
    }, 800);
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/80 backdrop-blur-sm flex items-center justify-center p-4">
      <div className="w-full max-w-md bg-[#161B22] border border-[#30363D] rounded-3xl overflow-hidden shadow-2xl flex flex-col">
        {/* Header */}
        <div className="px-6 py-4 border-b border-[#30363D] flex items-center justify-between">
          <div className="flex items-center space-x-2">
            <Shield className="w-5 h-5 text-cyan-400" />
            <h2 className="font-bold text-lg text-white">Maryam Settings</h2>
          </div>
          <button 
            onClick={onClose}
            className="p-1.5 text-gray-400 hover:text-white rounded-lg"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Content */}
        <form onSubmit={handleSave} className="p-6 space-y-5">
          <div>
            <label className="block text-xs font-semibold text-gray-300 uppercase tracking-wider mb-2">
              Profile Display Name
            </label>
            <div className="relative">
              <User className="w-4 h-4 text-gray-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={displayName}
                onChange={(e) => setDisplayName(e.target.value)}
                className="w-full bg-[#0D1117] border border-[#30363D] rounded-xl pl-9 pr-4 py-2.5 text-sm text-gray-100 focus:outline-none focus:border-cyan-500 transition"
                required
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-gray-300 uppercase tracking-wider mb-2">
              Status Bio
            </label>
            <input
              type="text"
              value={bio}
              onChange={(e) => setBio(e.target.value)}
              className="w-full bg-[#0D1117] border border-[#30363D] rounded-xl px-4 py-2.5 text-sm text-gray-100 focus:outline-none focus:border-cyan-500 transition"
              placeholder="e.g. 🔒 Encrypted with Maryam"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-cyan-300 uppercase tracking-wider mb-2 flex items-center space-x-1.5">
              <Sparkles className="w-3.5 h-3.5 text-cyan-400" />
              <span>Gemini API Key (Optional)</span>
            </label>
            <div className="relative">
              <Key className="w-4 h-4 text-gray-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="password"
                value={geminiKey}
                onChange={(e) => setGeminiKey(e.target.value)}
                placeholder="AIzaSy..."
                className="w-full bg-[#0D1117] border border-[#30363D] rounded-xl pl-9 pr-4 py-2.5 text-sm text-gray-100 focus:outline-none focus:border-cyan-500 transition"
              />
            </div>
            <p className="text-[11px] text-gray-400 mt-1">
              Enables live Gemini 1.5 Flash models and Google Search Grounding.
            </p>
          </div>

          <div className="p-3.5 rounded-xl bg-[#0D1117] border border-[#30363D] text-xs space-y-1.5">
            <div className="font-semibold text-gray-300 flex items-center space-x-1.5">
              <Lock className="w-3.5 h-3.5 text-emerald-400" />
              <span>Security & Cipher Status</span>
            </div>
            <p className="text-gray-400">
              Algorithm: <span className="text-cyan-400 font-mono">AES-256-GCM + PBKDF2</span>
            </p>
            <p className="text-gray-400">
              WebRTC: <span className="text-emerald-400 font-mono">DTLS / SRTP active</span>
            </p>
          </div>

          <div className="pt-2">
            <button
              type="submit"
              className="w-full py-3 rounded-xl bg-cyan-500 hover:bg-cyan-400 text-black font-bold text-sm transition flex items-center justify-center space-x-2 shadow-lg shadow-cyan-900/30"
            >
              {saved ? (
                <>
                  <Check className="w-4 h-4" />
                  <span>Saved!</span>
                </>
              ) : (
                <span>Save Changes</span>
              )}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
