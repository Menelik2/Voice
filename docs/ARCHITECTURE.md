# Amharic Voice Keyboard – Architecture

**Project**: አማርኛ የድምፅ ቁልፍ ሰሌዳ  
**Repo**: https://github.com/Menelik2/Voice  
**Package**: `com.menelik.amharic_voice_keyboard`

## Goals (non-negotiable)

1. Real system keyboard (Android InputMethodService + iOS Keyboard Extension)
2. Accurate Amharic (Ge’ez) speech → text
3. Insert text into any app (Telegram, WhatsApp, SMS, Gmail, browsers…)
4. Privacy: no keystroke logging, no silent recording, no password capture
5. Provider abstraction so speech engines can be swapped

## High-level architecture

```
Flutter Main App
  ├── Onboarding & Settings
  ├── Privacy controls
  ├── Personal dictionary / favorites
  └── Optional Firebase Auth + Firestore sync

Native Keyboard Layer
  ├── Android: AmharicIME (InputMethodService)
  └── iOS: Keyboard Extension (UIInputViewController)

Speech Layer (abstract)
  ├── GoogleChirpProvider  (primary – Chirp 3 via Cloud Function)
  ├── AddisScribeProvider  (Ethiopian specialist – future)
  └── PlatformNativeProvider (fallback only, limited Amharic)

Backend
  └── Firebase Cloud Functions
        └── transcribeSpeech (proxies Google STT, App Check enforced)
```

## Why Flutter alone is not enough

Flutter cannot register as a system-wide IME on Android or as a keyboard extension on iOS.  
We therefore:

- Use Flutter for the companion app (onboarding, settings, dictionary).
- Implement a real `InputMethodService` in Kotlin for Android.
- Implement a real Keyboard Extension in Swift for iOS.
- Communicate between the keyboard process and the main app via shared storage / MethodChannels where needed.

## Speech recognition decision (Phase 1 research)

| Provider              | Amharic support | Approx WER | Streaming | Notes                          |
|-----------------------|-----------------|------------|-----------|--------------------------------|
| Google Chirp 3        | Official am-ET  | ~29–32%    | Yes       | Best mainstream cloud option   |
| Addis Scribe          | Native          | ~27–28%    | Yes       | Strong Ethiopian specialist    |
| SaarAI Amharic-ASR-v3 | Open            | ~24%       | Offline   | Best open model, needs hosting |
| Platform native       | Weak / none     | Device dep.| Limited   | iOS has no am-ET               |

**Primary path**: Google Cloud Speech-to-Text V2 Chirp 3 via secure Cloud Function.  
API keys never ship in the client.

## Privacy rules enforced in code

- Microphone only starts on explicit user action (mic button).
- Recording indicator is always visible while active.
- Ordinary keystrokes are never sent to any backend.
- Passwords / secure fields are never logged.
- Transcripts and audio are not stored by default.
- User can delete any stored data.

## Development phases

1. Project architecture & feasibility          ← current
2. Flutter app + onboarding
3. Native Android keyboard (IME)
4. Amharic speech recognition integration
5. Amharic text post-processing
6. Native iOS keyboard extension
7. Firebase + App Check + security
8. UI/UX polish
9. Testing (WER/CER + device)
10. Play Store / App Store preparation
