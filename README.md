# Amharic Voice Keyboard – አማርኛ የድምፅ ቁልፍ ሰሌዳ

Production-ready system keyboard that converts natural Amharic speech into accurate Ge'ez (ፊደል) text and inserts it into any app (Telegram, WhatsApp, SMS, Gmail, browsers, etc.).

## Status

**Phase 1 + Phase 2 complete** (architecture + Flutter foundation + Android IME skeleton).

## Architecture highlights

- Flutter companion app (onboarding, settings, privacy, dictionary)
- Native Android `InputMethodService` (Kotlin)
- Native iOS Keyboard Extension (planned)
- Speech provider abstraction (Google Chirp 3 primary)
- Secure Firebase Cloud Function proxy (API keys never in client)
- Privacy-first: no keystroke logging, no silent recording

## Key files already created

- `lib/services/speech/speech_provider.dart` – abstract engine interface
- `lib/services/speech/google_chirp_provider.dart` – production provider
- `lib/services/text_processing/amharic_text_processor.dart` – punctuation & cleanup
- `android/.../keyboard/AmharicIME.kt` – system keyboard service
- `docs/ARCHITECTURE.md` & `docs/SPEECH_RESEARCH.md`

## Next phases

3. Complete Android keyboard UI + mic capture  
4. Wire Google Chirp 3 via Cloud Function  
5. Amharic text post-processing polish  
6. iOS Keyboard Extension  
7. Firebase App Check + security  
8. UI polish & testing  
9. Play Store release preparation

## Package

`com.menelik.amharic_voice_keyboard`
