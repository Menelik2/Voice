package com.menelik.amharic_voice_keyboard.keyboard

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection

/**
 * Production Android Input Method Service for Amharic Voice Keyboard.
 *
 * Users must enable it in:
 * Settings → System → Languages & input → Virtual keyboard.
 */
class AmharicIME : InputMethodService() {

    private var inputConnection: InputConnection? = null
    private var keyboardView: View? = null

    companion object {
        const val CHANNEL = "com.menelik.amharic_voice_keyboard/ime"
    }

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(
            resources.getIdentifier("keyboard_view", "layout", packageName),
            null
        )
        keyboardView = view
        setupKeyboardButtons(view)
        return view
    }

    private fun setupKeyboardButtons(root: View) {
        val micButton = root.findViewById<View>(
            resources.getIdentifier("btn_mic", "id", packageName)
        )
        micButton?.setOnClickListener {
            startVoiceInput()
        }

        val backspace = root.findViewById<View>(
            resources.getIdentifier("btn_backspace", "id", packageName)
        )
        backspace?.setOnClickListener {
            inputConnection?.deleteSurroundingText(1, 0)
        }

        val enter = root.findViewById<View>(
            resources.getIdentifier("btn_enter", "id", packageName)
        )
        enter?.setOnClickListener {
            inputConnection?.performEditorAction(EditorInfo.IME_ACTION_DONE)
        }
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        inputConnection = currentInputConnection
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        inputConnection = currentInputConnection
    }

    /** Insert recognized Amharic text into the currently focused field. */
    fun commitText(text: String) {
        val ic = currentInputConnection ?: return
        ic.commitText(text, 1)
    }

    private fun startVoiceInput() {
        // Microphone capture + speech recognition will be wired in Phase 4.
        // Audio is sent to the secure Cloud Function proxy.
        // Result is committed via commitText().
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}
