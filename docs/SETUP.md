# Setup & Testing Guide – Amharic Voice Keyboard

## Prerequisites

- Flutter 3.24+
- Android Studio / Android SDK (API 28+)
- Firebase project (for speech recognition)
- Google Cloud project with Speech-to-Text API enabled

## 1. Clone & install

```bash
git clone https://github.com/Menelik2/Voice.git
cd Voice
flutter pub get
```

## 2. Firebase

1. Create a Firebase project.
2. Add an Android app with package `com.menelik.amharic_voice_keyboard`.
3. Download `google-services.json` → place in `android/app/`.
4. Enable **Cloud Functions**, **App Check**, and (optionally) **Authentication**.
5. In Google Cloud Console, enable **Cloud Speech-to-Text API** and create a service account with the Speech Client role. Give the Cloud Function access to that account.

## 3. Deploy the speech proxy

```bash
cd functions
npm install
npm run build
firebase deploy --only functions:transcribeSpeech
```

## 4. Run on device

```bash
flutter run
```

### Enable the keyboard

1. Open the app → follow onboarding.
2. Grant microphone permission.
3. Open system **Settings → System → Languages & input → On-screen keyboard → Manage keyboards** and enable **Amharic Voice Keyboard**.
4. In any text field, long-press the globe / keyboard icon and select **Amharic Voice Keyboard** (or አማርኛ).

## 5. Test voice typing

1. Open Telegram / WhatsApp / Messages / Gmail.
2. Focus a text field.
3. Switch to Amharic Voice Keyboard.
4. Tap the large green microphone.
5. Speak clearly in Amharic.
6. Tap the mic again (or wait) → text should appear in the field.

## Current limitations (honest)

- Real Google Chirp recognition requires the Cloud Function to be deployed and credentials configured.
- Until then the IME shows a demo Amharic sentence so you can verify the full insert path works.
- iOS Keyboard Extension is not yet implemented (Phase 6).
- Full Amharic QWERTY / fidel layout keys are coming in the next UI pass.

## Privacy

- Recording only starts when the user taps the mic.
- No keystrokes are ever sent to any server.
- Audio is sent only to the secured Cloud Function and is not stored by default.
