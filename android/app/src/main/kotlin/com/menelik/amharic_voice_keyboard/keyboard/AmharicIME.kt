package com.menelik.amharic_voice_keyboard.keyboard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import java.io.File
import java.io.IOException

/**
 * Production Android Input Method Service for Amharic Voice Keyboard.
 * Users enable it in Settings → System → Languages & input → On-screen keyboard.
 */
class AmharicIME : InputMethodService() {

    private var inputConnection: InputConnection? = null
    private var keyboardView: View? = null
    private var previewText: TextView? = null
    private var micButton: ImageButton? = null
    private var statusText: TextView? = null

    private var mediaRecorder: MediaRecorder? = null
    private var audioFile: File? = null
    private var isRecording = false
    private var recordingStartTime = 0L

    private val handler = Handler(Looper.getMainLooper())
    private val durationUpdater = object : Runnable {
        override fun run() {
            if (isRecording) {
                val elapsed = (System.currentTimeMillis() - recordingStartTime) / 1000
                statusText?.text = "🔴 $elapsed ሰከንድ • እያዳመጠ ነው"
                handler.postDelayed(this, 500)
            }
        }
    }

    companion object {
        private const val MAX_DURATION_MS = 120_000L
    }

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(
            resources.getIdentifier("keyboard_view", "layout", packageName),
            null
        )
        keyboardView = view
        bindViews(view)
        return view
    }

    private fun bindViews(root: View) {
        previewText = root.findViewById(resources.getIdentifier("txt_preview", "id", packageName))
        statusText = root.findViewById(resources.getIdentifier("txt_status", "id", packageName))
        micButton = root.findViewById(resources.getIdentifier("btn_mic", "id", packageName))

        micButton?.setOnClickListener {
            if (isRecording) stopRecordingAndTranscribe() else startVoiceInput()
        }

        root.findViewById<View>(resources.getIdentifier("btn_backspace", "id", packageName))
            ?.setOnClickListener { currentInputConnection?.deleteSurroundingText(1, 0) }

        root.findViewById<View>(resources.getIdentifier("btn_enter", "id", packageName))
            ?.setOnClickListener { currentInputConnection?.performEditorAction(EditorInfo.IME_ACTION_DONE) }

        root.findViewById<View>(resources.getIdentifier("btn_space", "id", packageName))
            ?.setOnClickListener { currentInputConnection?.commitText(" ", 1) }

        root.findViewById<View>(resources.getIdentifier("btn_clear", "id", packageName))
            ?.setOnClickListener {
                previewText?.text = ""
                statusText?.text = "ድምጽ ለመጀመር ማይክሮፎኑን ይጫኑ"
            }

        root.findViewById<View>(resources.getIdentifier("btn_settings", "id", packageName))
            ?.setOnClickListener {
                val intent = packageManager.getLaunchIntentForPackage(packageName)
                intent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            }
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        inputConnection = currentInputConnection
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        inputConnection = currentInputConnection
        if (!isRecording) {
            statusText?.text = "ድምጽ ለመጀመር ማይክሮፎኑን ይጫኑ"
            previewText?.text = ""
        }
    }

    private fun startVoiceInput() {
        if (!hasMicrophonePermission()) {
            statusText?.text = "⚠️ የማይክሮፎን ፍቃድ ያስፈልጋል"
            Toast.makeText(this, "እባኮዎ መተግበሪያውን ከፍተው የማይክሮፎን ፍቃድ ይስጡ", Toast.LENGTH_LONG).show()
            val intent = packageManager.getLaunchIntentForPackage(packageName)
            intent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            return
        }

        try {
            audioFile = File(cacheDir, "voice_${System.currentTimeMillis()}.m4a")
            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(16000)
                setOutputFile(audioFile!!.absolutePath)
                prepare()
                start()
            }

            isRecording = true
            recordingStartTime = System.currentTimeMillis()
            micButton?.isSelected = true
            statusText?.text = "🔴 እያዳመጠ ነው…"
            previewText?.text = ""
            handler.post(durationUpdater)

            handler.postDelayed({
                if (isRecording) stopRecordingAndTranscribe()
            }, MAX_DURATION_MS)

        } catch (e: IOException) {
            statusText?.text = "ስህተት: ማይክሮፎን ማስጀመር አልተቻለም"
            cleanupRecorder()
        }
    }

    private fun stopRecordingAndTranscribe() {
        if (!isRecording) return
        handler.removeCallbacks(durationUpdater)
        isRecording = false
        micButton?.isSelected = false
        statusText?.text = "⏳ እያሰራ ነው…"

        try {
            mediaRecorder?.apply { stop(); release() }
        } catch (_: Exception) {}
        mediaRecorder = null

        val file = audioFile
        if (file == null || !file.exists() || file.length() < 1000) {
            statusText?.text = "ድምጽ አልተያዘም። እንደገና ይሞክሩ።"
            return
        }
        transcribeAudio(file)
    }

    private fun transcribeAudio(file: File) {
        // Phase 4: Call Firebase Cloud Function `transcribeSpeech` with base64 audio.
        // Placeholder demonstrates the full commit path until the function is deployed.
        handler.postDelayed({
            onTranscriptionResult("ሰላም፣ እንዴት ነዎት?", isFinal = true)
        }, 800)
    }

    private fun onTranscriptionResult(text: String, isFinal: Boolean) {
        previewText?.text = text
        if (isFinal) {
            statusText?.text = "✅ ግሑፍ ዕግጅ ነው"
            commitText(text)
            statusText?.text = "✅ ግሑፍ ተገብቷል"
            handler.postDelayed({
                previewText?.text = ""
                statusText?.text = "ድምጽ ለመጀመር ማይክሮፎኑን ይጫኑ"
            }, 1500)
        }
    }

    fun commitText(text: String) {
        currentInputConnection?.commitText(text, 1)
    }

    private fun hasMicrophonePermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun cleanupRecorder() {
        try { mediaRecorder?.release() } catch (_: Exception) {}
        mediaRecorder = null
        isRecording = false
        micButton?.isSelected = false
        handler.removeCallbacks(durationUpdater)
    }

    override fun onDestroy() {
        cleanupRecorder()
        super.onDestroy()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        if (isRecording) stopRecordingAndTranscribe()
        super.onFinishInputView(finishingInput)
    }
}
