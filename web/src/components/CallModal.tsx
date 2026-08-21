import React, { useEffect, useRef, useState } from 'react';
import { CallState } from '../types';
import { 
  PhoneOff, 
  Mic, 
  MicOff, 
  Video, 
  VideoOff, 
  ShieldCheck,
  Lock
} from 'lucide-react';
import { WebRtcService } from '../services/webrtc';

interface CallModalProps {
  callState: CallState;
  onEndCall: () => void;
}

export const CallModal: React.FC<CallModalProps> = ({ callState, onEndCall }) => {
  const [isMuted, setIsMuted] = useState(false);
  const [isVideoOff, setIsVideoOff] = useState(callState.callType === 'audio');
  const [seconds, setSeconds] = useState(0);
  const localVideoRef = useRef<HTMLVideoElement>(null);

  useEffect(() => {
    let timer = setInterval(() => {
      setSeconds(s => s + 1);
    }, 1000);

    // Initialize local media
    WebRtcService.startLocalMedia(callState.callType === 'video').then((stream) => {
      if (stream && localVideoRef.current) {
        localVideoRef.current.srcObject = stream;
      }
    });

    return () => {
      clearInterval(timer);
      WebRtcService.stopLocalMedia();
    };
  }, [callState.callType]);

  const handleToggleMic = () => {
    const next = !isMuted;
    setIsMuted(next);
    WebRtcService.toggleAudio(!next);
  };

  const handleToggleVideo = () => {
    const next = !isVideoOff;
    setIsVideoOff(next);
    WebRtcService.toggleVideo(!next);
  };

  const formatDuration = (sec: number) => {
    const m = Math.floor(sec / 60);
    const s = sec % 60;
    return `${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}`;
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/90 backdrop-blur-md flex items-center justify-center p-4">
      <div className="w-full max-w-lg bg-[#161B22] border border-[#30363D] rounded-3xl overflow-hidden shadow-2xl flex flex-col items-center p-6 relative text-center">
        {/* Security Header */}
        <div className="flex items-center space-x-1.5 px-3 py-1 rounded-full bg-cyan-500/10 border border-cyan-500/30 text-cyan-400 text-xs font-semibold mb-6">
          <Lock className="w-3.5 h-3.5" />
          <span>Peer-to-Peer End-to-End Encrypted Call</span>
        </div>

        {/* Video or Avatar Display */}
        {callState.callType === 'video' && !isVideoOff ? (
          <div className="w-full h-64 bg-black rounded-2xl overflow-hidden relative mb-6 border border-[#30363D]">
            <video 
              ref={localVideoRef} 
              autoPlay 
              playsInline 
              muted 
              className="w-full h-full object-cover mirror"
            />
            <div className="absolute bottom-2 left-2 bg-black/60 backdrop-blur-sm px-2.5 py-1 rounded-lg text-xs text-white">
              You
            </div>
          </div>
        ) : (
          <div className="my-8 flex flex-col items-center">
            <div className="w-24 h-24 rounded-3xl bg-gradient-to-tr from-cyan-600 to-emerald-600 flex items-center justify-center text-white font-bold text-3xl shadow-xl shadow-cyan-900/30 mb-4 animate-pulse">
              {callState.remoteUserName.slice(0, 2).toUpperCase()}
            </div>
            <h2 className="text-xl font-bold text-white mb-1">{callState.remoteUserName}</h2>
            <p className="text-sm text-emerald-400 font-medium">Connected • {formatDuration(seconds)}</p>
          </div>
        )}

        {/* Call Controls */}
        <div className="flex items-center space-x-4 mt-4">
          <button
            onClick={handleToggleMic}
            className={`p-4 rounded-2xl transition shadow-lg ${
              isMuted 
                ? 'bg-red-500/20 text-red-400 border border-red-500/40' 
                : 'bg-[#1F242C] text-gray-200 hover:text-white border border-[#30363D]'
            }`}
            title={isMuted ? "Unmute Mic" : "Mute Mic"}
          >
            {isMuted ? <MicOff className="w-6 h-6" /> : <Mic className="w-6 h-6" />}
          </button>

          {callState.callType === 'video' && (
            <button
              onClick={handleToggleVideo}
              className={`p-4 rounded-2xl transition shadow-lg ${
                isVideoOff 
                  ? 'bg-red-500/20 text-red-400 border border-red-500/40' 
                  : 'bg-[#1F242C] text-gray-200 hover:text-white border border-[#30363D]'
              }`}
              title={isVideoOff ? "Turn On Camera" : "Turn Off Camera"}
            >
              {isVideoOff ? <VideoOff className="w-6 h-6" /> : <Video className="w-6 h-6" />}
            </button>
          )}

          <button
            onClick={onEndCall}
            className="p-4 rounded-2xl bg-red-600 hover:bg-red-500 text-white font-bold transition shadow-lg shadow-red-950/50"
            title="End Call"
          >
            <PhoneOff className="w-6 h-6" />
          </button>
        </div>
      </div>
    </div>
  );
};
