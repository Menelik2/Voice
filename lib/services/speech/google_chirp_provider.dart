import 'dart:async';
import 'package:cloud_functions/cloud_functions.dart';
import 'package:flutter/foundation.dart';
import 'speech_provider.dart';

/// Production speech provider using Google Cloud Speech-to-Text
/// via a secure Firebase Cloud Function proxy.
/// API credentials never leave the backend.
class GoogleChirpProvider implements SpeechProvider {
  final FirebaseFunctions _functions;
  StreamController<SpeechResult>? _resultController;

  GoogleChirpProvider({FirebaseFunctions? functions})
      : _functions = functions ?? FirebaseFunctions.instance;

  @override
  String get id => 'google_chirp3';

  @override
  String get displayName => 'Google Chirp 3 (Amharic)';

  @override
  List<String> get supportedLanguageCodes => const ['am-ET', 'en-US', 'en-GB'];

  @override
  bool get supportsOffline => false;

  @override
  bool get supportsStreaming => true;

  @override
  Future<void> initialize() async {}

  @override
  Future<bool> isAvailable({String languageCode = 'am-ET'}) async {
    return supportedLanguageCodes.contains(languageCode);
  }

  @override
  Stream<SpeechResult> startListening({
    required String languageCode,
    bool continuous = true,
    Duration? maxDuration,
  }) {
    _resultController?.close();
    _resultController = StreamController<SpeechResult>.broadcast();
    return _resultController!.stream;
  }

  /// Call with base64 audio captured by the native IME layer.
  Future<SpeechResult> transcribeBase64({
    required String audioBase64,
    required String languageCode,
  }) async {
    try {
      final callable = _functions.httpsCallable(
        'transcribeSpeech',
        options: HttpsCallableOptions(timeout: const Duration(seconds: 45)),
      );

      final response = await callable.call(<String, dynamic>{
        'languageCode': languageCode,
        'audioBase64': audioBase64,
        'enableAutomaticPunctuation': true,
      });

      final data = Map<String, dynamic>.from(response.data as Map);
      final transcript = (data['transcript'] as String?)?.trim() ?? '';
      final confidence = (data['confidence'] as num?)?.toDouble();

      return SpeechResult(
        text: transcript,
        isFinal: true,
        confidence: confidence,
        languageCode: languageCode,
        providerId: id,
        metadata: data,
      );
    } on FirebaseFunctionsException catch (e) {
      debugPrint('GoogleChirpProvider error: ${e.code} ${e.message}');
      rethrow;
    }
  }

  @override
  Future<void> stopListening() async {}

  @override
  Future<void> cancel() async {
    await _resultController?.close();
  }

  @override
  Future<void> dispose() async {
    await cancel();
  }
}
