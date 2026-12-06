# Amharic Voice Keyboard – አማርኛ የድምፅ ቁልፍ ሰሌዳ

Production-ready system keyboard that converts natural Amharic speech into accurate Ge'ez (ፊደል) text and inserts it into any app (Telegram, WhatsApp, SMS, Gmail, browsers, etc.).

## Features

- **System keyboard** (Android InputMethodService)
- **Amharic fidel layout** with 7-order selector
- **English QWERTY** + Symbols modes
- **Voice typing** → Amharic (am-ET) via Google Cloud Speech-to-Text
- **Ethiopic punctuation** (። ፣ ፤ …) per Unicode standards
- Privacy-first: no keystroke logging, mic only on explicit user action

## Architecture

```
Flutter companion app (onboarding, settings)
    ↕
Android AmharicIME (InputMethodService)
    → MediaRecorder (AAC 16 kHz)
    → base64 → Firebase Cloud Function `transcribeSpeech`
    → Google Cloud STT (am-ET)
    → commitText() into any focused field
```

## Setup

1. Clone the repo
2. `flutter pub get`
3. Add `android/app/google-services.json` from your Firebase project
4. Enable Cloud Speech-to-Text API + deploy `functions/`
5. Set `TRANSCRIBE_URL` in `AmharicIME.kt` to your function URL
6. `flutter run`

### Enable the keyboard

Settings → System → Languages & input → On-screen keyboard → Manage keyboards → enable **Amharic Voice Keyboard**

## Package

`com.menelik.amharic_voice_keyboard`

## License

Private – All rights reserved.
