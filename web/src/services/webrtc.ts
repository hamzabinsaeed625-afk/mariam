/**
 * WebRTC Calling & Media Stream Service for Maryam Web
 */

export class WebRtcService {
  private static localStream: MediaStream | null = null;

  static async startLocalMedia(video: boolean = false): Promise<MediaStream | null> {
    try {
      if (navigator.mediaDevices && navigator.mediaDevices.getUserMedia) {
        const stream = await navigator.mediaDevices.getUserMedia({
          audio: true,
          video: video ? { width: { ideal: 1280 }, height: { ideal: 720 } } : false
        });
        this.localStream = stream;
        return stream;
      }
    } catch (err) {
      console.warn("Could not acquire media devices:", err);
    }
    return null;
  }

  static stopLocalMedia() {
    if (this.localStream) {
      this.localStream.getTracks().forEach(track => track.stop());
      this.localStream = null;
    }
  }

  static toggleAudio(enabled: boolean) {
    if (this.localStream) {
      this.localStream.getAudioTracks().forEach(track => {
        track.enabled = enabled;
      });
    }
  }

  static toggleVideo(enabled: boolean) {
    if (this.localStream) {
      this.localStream.getVideoTracks().forEach(track => {
        track.enabled = enabled;
      });
    }
  }
}
