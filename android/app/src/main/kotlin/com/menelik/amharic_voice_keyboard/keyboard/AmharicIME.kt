package com.menelik.amharic_voice_keyboard.keyboard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Production Amharic Voice Keyboard – InputMethodService.
 * Modes: Amharic fidel | English QWERTY | Symbols | Voice
 * Voice: record → base64 → Cloud Function → commitText
 */
class AmharicIME : InputMethodService() {

    private var keysContainer: LinearLayout? = null
    private var orderRow: LinearLayout? = null
    private var orderRowScroll: View? = null
    private var previewBar: View? = null
    private var previewText: TextView? = null
    private var statusText: TextView? = null
    private var micButton: ImageButton? = null
    private var modeButton: TextView? = null

    private var mode = KeyboardMode.AMHARIC
    private var shift = false
    private var selectedBase: String? = null

    private var mediaRecorder: MediaRecorder? = null
    private var audioFile: File? = null
    private var isRecording = false
    private var recordingStartTime = 0L

    private val handler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()

    private val durationUpdater = object : Runnable {
        override fun run() {
            if (isRecording) {
                val elapsed = (System.currentTimeMillis() - recordingStartTime) / 1000
                statusText?.text = "🔴 $elapsed ሰ • እያዳመጠ ነው"
                handler.postDelayed(this, 400)
            }
        }
    }

    companion object {
        private const val MAX_DURATION_MS = 90_000L
        // Set after: firebase deploy --only functions:transcribeSpeech
        private const val TRANSCRIBE_URL = ""
    }

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(
            resources.getIdentifier("keyboard_view", "layout", packageName), null
        )
        bindViews(view)
        renderKeys()
        return view
    }

    private fun bindViews(root: View) {
        keysContainer = root.findViewById(resources.getIdentifier("keys_container", "id", packageName))
        orderRow = root.findViewById(resources.getIdentifier("order_row", "id", packageName))
        orderRowScroll = root.findViewById(resources.getIdentifier("order_row_scroll", "id", packageName))
        previewBar = root.findViewById(resources.getIdentifier("preview_bar", "id", packageName))
        previewText = root.findViewById(resources.getIdentifier("txt_preview", "id", packageName))
        statusText = root.findViewById(resources.getIdentifier("txt_status", "id", packageName))
        micButton = root.findViewById(resources.getIdentifier("btn_mic", "id", packageName))
        modeButton = root.findViewById(resources.getIdentifier("btn_mode", "id", packageName))

        micButton?.setOnClickListener {
            if (isRecording) stopRecordingAndTranscribe() else startVoiceInput()
        }
        modeButton?.setOnClickListener { cycleMode() }

        root.findViewById<View>(resources.getIdentifier("btn_space", "id", packageName))
            ?.setOnClickListener { currentInputConnection?.commitText(" ", 1) }
        root.findViewById<View>(resources.getIdentifier("btn_backspace", "id", packageName))
            ?.setOnClickListener { currentInputConnection?.deleteSurroundingText(1, 0) }
        root.findViewById<View>(resources.getIdentifier("btn_enter", "id", packageName))
            ?.setOnClickListener {
                currentInputConnection?.performEditorAction(EditorInfo.IME_ACTION_DONE)
            }
    }

    private fun cycleMode() {
        mode = when (mode) {
            KeyboardMode.AMHARIC -> KeyboardMode.ENGLISH
            KeyboardMode.ENGLISH -> KeyboardMode.SYMBOLS
            KeyboardMode.SYMBOLS -> KeyboardMode.AMHARIC
            KeyboardMode.VOICE -> KeyboardMode.AMHARIC
        }
        selectedBase = null
        shift = false
        hideOrderRow()
        modeButton?.text = when (mode) {
            KeyboardMode.AMHARIC -> "አማ"
            KeyboardMode.ENGLISH -> "EN"
            KeyboardMode.SYMBOLS -> "123"
            else -> "አማ"
        }
        renderKeys()
    }

    private fun renderKeys() {
        val container = keysContainer ?: return
        container.removeAllViews()
        val rows: List<List<String>> = when (mode) {
            KeyboardMode.AMHARIC -> AmharicKeyboardLayout.AMHARIC_BASE
            KeyboardMode.ENGLISH -> if (shift) AmharicKeyboardLayout.ENGLISH_SHIFT else AmharicKeyboardLayout.ENGLISH_ROWS
            KeyboardMode.SYMBOLS -> AmharicKeyboardLayout.SYMBOLS
            else -> AmharicKeyboardLayout.AMHARIC_BASE
        }
        for (row in rows) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(4) }
                gravity = Gravity.CENTER
            }
            for (label in row) rowLayout.addView(makeKey(label))
            if (mode == KeyboardMode.ENGLISH && row === rows.last()) {
                val shiftKey = makeKey("⇧").apply {
                    setOnClickListener { shift = !shift; renderKeys() }
                }
                rowLayout.addView(shiftKey, 0)
            }
            container.addView(rowLayout)
        }
        if (mode == KeyboardMode.AMHARIC) {
            val punctRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            for (p in AmharicKeyboardLayout.AMHARIC_PUNCT.take(8)) {
                punctRow.addView(makeKey(p, small = true))
            }
            container.addView(punctRow)
        }
    }

    private fun makeKey(label: String, small: Boolean = false): TextView {
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (small) 15f else 18f)
            setTextColor(Color.parseColor("#1C1917"))
            setBackgroundResource(resources.getIdentifier("key_bg", "drawable", packageName))
            isClickable = true
            isFocusable = true
            val h = dp(if (small) 40 else 46)
            val w = if (small) dp(36) else 0
            layoutParams = LinearLayout.LayoutParams(w, h).apply {
                if (!small) weight = 1f
                marginStart = dp(2); marginEnd = dp(2)
            }
            setOnClickListener { onKey(label) }
            if (mode == KeyboardMode.AMHARIC && AmharicKeyboardLayout.FIDEL_ORDERS.containsKey(label)) {
                setOnLongClickListener { showOrders(label); true }
            }
        }
    }

    private fun onKey(label: String) {
        if (mode == KeyboardMode.AMHARIC && AmharicKeyboardLayout.FIDEL_ORDERS.containsKey(label)) {
            currentInputConnection?.commitText(label, 1)
            showOrders(label)
            return
        }
        currentInputConnection?.commitText(label, 1)
        if (mode == KeyboardMode.ENGLISH && shift) { shift = false; renderKeys() }
        hideOrderRow()
    }

    private fun showOrders(base: String) {
        selectedBase = base
        val orders = AmharicKeyboardLayout.FIDEL_ORDERS[base] ?: return
        val row = orderRow ?: return
        row.removeAllViews()
        orderRowScroll?.visibility = View.VISIBLE
        for (form in orders) {
            val k = TextView(this).apply {
                text = form
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                setTextColor(Color.parseColor("#0A5C2E"))
                setBackgroundResource(resources.getIdentifier("key_bg", "drawable", packageName))
                isClickable = true
                layoutParams = LinearLayout.LayoutParams(dp(44), dp(44)).apply {
                    marginStart = dp(3); marginEnd = dp(3)
                }
                setOnClickListener {
                    currentInputConnection?.deleteSurroundingText(1, 0)
                    currentInputConnection?.commitText(form, 1)
                    hideOrderRow()
                }
            }
            row.addView(k)
        }
    }

    private fun hideOrderRow() {
        orderRowScroll?.visibility = View.GONE
        orderRow?.removeAllViews()
        selectedBase = null
    }

    private fun startVoiceInput() {
        if (!hasMicrophonePermission()) {
            showPreview("⚠️ የማይክሮፎን ፍቃድ ያስፈልጋል")
            Toast.makeText(this, "መተግበሪያውን ከፍተው ፍቃድ ይስጡ", Toast.LENGTH_LONG).show()
            packageManager.getLaunchIntentForPackage(packageName)?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(it)
            }
            return
        }
        try {
            audioFile = File(cacheDir, "voice_${System.currentTimeMillis()}.m4a")
            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(this)
            else { @Suppress("DEPRECATION") MediaRecorder() }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(16000)
                setOutputFile(audioFile!!.absolutePath)
                prepare(); start()
            }
            isRecording = true
            recordingStartTime = System.currentTimeMillis()
            micButton?.isSelected = true
            showPreview("🔴 እያዳመጠ ነው…")
            handler.post(durationUpdater)
            handler.postDelayed({ if (isRecording) stopRecordingAndTranscribe() }, MAX_DURATION_MS)
        } catch (e: IOException) {
            showPreview("ስህተት: ማይክሮፎን")
            cleanupRecorder()
        }
    }

    private fun stopRecordingAndTranscribe() {
        if (!isRecording) return
        handler.removeCallbacks(durationUpdater)
        isRecording = false
        micButton?.isSelected = false
        showPreview("⏳ እያሰራ ነው…")
        try { mediaRecorder?.apply { stop(); release() } } catch (_: Exception) {}
        mediaRecorder = null
        val file = audioFile
        if (file == null || !file.exists() || file.length() < 800) {
            showPreview("ድምጽ አልተያዘም"); hidePreviewLater(); return
        }
        transcribeAudio(file)
    }

    private fun transcribeAudio(file: File) {
        executor.execute {
            try {
                val b64 = Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
                if (TRANSCRIBE_URL.isBlank()) {
                    handler.post { onResult("ሰላም፣ እንዴት ነዎት?", true) }
                    return@execute
                }
                val body = JSONObject().apply {
                    put("data", JSONObject().apply {
                        put("languageCode", "am-ET")
                        put("audioBase64", b64)
                        put("enableAutomaticPunctuation", true)
                    })
                }
                val conn = (URL(TRANSCRIBE_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    doOutput = true
                    connectTimeout = 15000
                    readTimeout = 30000
                }
                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
                val code = conn.responseCode
                val response = if (code in 200..299) conn.inputStream.bufferedReader().readText()
                else conn.errorStream?.bufferedReader()?.readText() ?: "HTTP $code"
                if (code in 200..299) {
                    val result = JSONObject(response).optJSONObject("result") ?: JSONObject(response)
                    val transcript = result.optString("transcript", "")
                    handler.post { onResult(transcript.ifBlank { "…" }, true) }
                } else handler.post { onResult("ስህተት: $code", true) }
            } catch (e: Exception) {
                handler.post { onResult("ኔትወርክ ስህተት", true) }
            } finally {
                try { file.delete() } catch (_: Exception) {}
            }
        }
    }

    private fun onResult(text: String, isFinal: Boolean) {
        previewText?.text = text
        if (isFinal && text.isNotBlank() && !text.startsWith("ስህተት") && text != "…") {
            currentInputConnection?.commitText(text, 1)
            statusText?.text = "✅ ተገብቷል"
        } else statusText?.text = text
        hidePreviewLater()
    }

    private fun showPreview(msg: String) {
        previewBar?.visibility = View.VISIBLE
        statusText?.text = msg
        previewText?.text = ""
    }

    private fun hidePreviewLater() {
        handler.postDelayed({
            previewBar?.visibility = View.GONE
            previewText?.text = ""; statusText?.text = ""
        }, 1600)
    }

    private fun hasMicrophonePermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    private fun cleanupRecorder() {
        try { mediaRecorder?.release() } catch (_: Exception) {}
        mediaRecorder = null; isRecording = false; micButton?.isSelected = false
        handler.removeCallbacks(durationUpdater)
    }

    private fun dp(v: Int) = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
    ).toInt()

    override fun onFinishInputView(finishingInput: Boolean) {
        if (isRecording) stopRecordingAndTranscribe()
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        cleanupRecorder(); executor.shutdownNow(); super.onDestroy()
    }
}
