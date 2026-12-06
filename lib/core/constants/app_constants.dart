/// Core constants for Amharic Voice Keyboard
class AppConstants {
  AppConstants._();

  static const String appName = 'Amharic Voice Keyboard';
  static const String appNameAmharic = 'አማርኛ የድምፅ ቁልፍ ሰሌዳ';
  static const String packageName = 'com.menelik.amharic_voice_keyboard';

  static const String defaultLanguageCode = 'am-ET';
  static const String englishLanguageCode = 'en-US';
  static const Duration maxRecordingDuration = Duration(minutes: 2);
  static const Duration partialResultInterval = Duration(milliseconds: 300);

  static const String speechProxyFunction = 'transcribeSpeech';

  static const String keyOnboardingComplete = 'onboarding_complete';
  static const String keyKeyboardEnabled = 'keyboard_enabled';
  static const String keyPreferredLanguage = 'preferred_language';
  static const String keyThemeMode = 'theme_mode';
  static const String keyHapticEnabled = 'haptic_enabled';
  static const String keyKeyboardHeight = 'keyboard_height';
  static const String keyPersonalDictionary = 'personal_dictionary';
  static const String keyFavoritePhrases = 'favorite_phrases';
  static const String keyPrivacyAccepted = 'privacy_accepted';

  static const String imeServiceClass =
      'com.menelik.amharic_voice_keyboard.keyboard.AmharicIME';

  static const bool storeRecordingsByDefault = false;
  static const bool storeTranscriptsByDefault = false;
}
