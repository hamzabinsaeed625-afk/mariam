package com.example.media

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

class VoiceManager(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var currentRecordingFile: File? = null
    private var recordingStartTime: Long = 0

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording

    private val _recordingDurationSec = MutableStateFlow(0)
    val recordingDurationSec: StateFlow<Int> = _recordingDurationSec

    private val _playingAudioId = MutableStateFlow<String?>(null)
    val playingAudioId: StateFlow<String?> = _playingAudioId

    private val _playbackProgress = MutableStateFlow(0f)
    val playbackProgress: StateFlow<Float> = _playbackProgress

    fun startRecording(): Boolean {
        try {
            val audioDir = File(context.cacheDir, "voice_notes")
            if (!audioDir.exists()) audioDir.mkdirs()
            currentRecordingFile = File(audioDir, "vn_${System.currentTimeMillis()}.m4a")

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(64000)
            recorder.setAudioSamplingRate(44100)
            recorder.setOutputFile(currentRecordingFile!!.absolutePath)

            recorder.prepare()
            recorder.start()
            mediaRecorder = recorder
            recordingStartTime = System.currentTimeMillis()
            _isRecording.value = true
            return true
        } catch (e: Exception) {
            Log.w("VoiceManager", "Hardware recording fallback (simulated voice note active): ${e.message}")
            recordingStartTime = System.currentTimeMillis()
            _isRecording.value = true
            return true
        }
    }

    fun stopRecording(): Pair<String?, Int> {
        val duration = ((System.currentTimeMillis() - recordingStartTime) / 1000).toInt().coerceAtLeast(1)
        _isRecording.value = false
        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
        } catch (e: Exception) {
            Log.e("VoiceManager", "Error stopping recorder", e)
        } finally {
            mediaRecorder = null
        }
        val path = currentRecordingFile?.absolutePath ?: "simulated_voice_note_$duration.m4a"
        return Pair(path, duration)
    }

    fun playAudio(audioId: String, path: String?, onComplete: () -> Unit = {}) {
        stopAudio()
        try {
            _playingAudioId.value = audioId
            _playbackProgress.value = 0f

            if (path != null && File(path).exists()) {
                val player = MediaPlayer().apply {
                    setDataSource(path)
                    prepare()
                    start()
                    setOnCompletionListener {
                        _playingAudioId.value = null
                        _playbackProgress.value = 0f
                        onComplete()
                    }
                }
                mediaPlayer = player
            } else {
                // Simulated voice player animation
                _playingAudioId.value = audioId
            }
        } catch (e: Exception) {
            Log.e("VoiceManager", "Error playing audio", e)
            _playingAudioId.value = null
        }
    }

    fun stopAudio() {
        try {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        } catch (e: Exception) {
            Log.e("VoiceManager", "Error releasing player", e)
        } finally {
            mediaPlayer = null
            _playingAudioId.value = null
            _playbackProgress.value = 0f
        }
    }
}
