import 'dart:async';

/// Abstract speech recognition provider.
/// Allows swapping engines (Google Chirp, Addis Scribe, platform native, etc.)
/// without rewriting the rest of the application.
abstract class SpeechProvider {
  String get id;
  String get displayName;
  List<String> get supportedLanguageCodes;
  bool get supportsOffline;
  bool get supportsStreaming;

  Future<void> initialize();
  Future<bool> isAvailable({String languageCode = 'am-ET'});

  Stream<SpeechResult> startListening({
    required String languageCode,
    bool continuous = true,
    Duration? maxDuration,
  });

  Future<void> stopListening();
  Future<void> cancel();
  Future<void> dispose();
}

class SpeechResult {
  final String text;
  final bool isFinal;
  final double? confidence;
  final String languageCode;
  final Duration? duration;
  final String? providerId;
  final Map<String, dynamic>? metadata;

  const SpeechResult({
    required this.text,
    required this.isFinal,
    this.confidence,
    required this.languageCode,
    this.duration,
    this.providerId,
    this.metadata,
  });

  @override
  String toString() =>
      'SpeechResult(text: "$text", isFinal: $isFinal, conf: $confidence)';
}

enum SpeechSessionState {
  idle,
  initializing,
  listening,
  processing,
  completed,
  error,
  cancelled,
}

class SpeechSession {
  final SpeechProvider provider;
  final String languageCode;

  SpeechSessionState state = SpeechSessionState.idle;
  String partialText = '';
  String finalText = '';
  String? errorMessage;
  DateTime? startedAt;

  final _controller = StreamController<SpeechSession>.broadcast();
  Stream<SpeechSession> get stream => _controller.stream;

  SpeechSession({required this.provider, required this.languageCode});

  void _notify() {
    if (!_controller.isClosed) _controller.add(this);
  }

  Future<void> start({bool continuous = true}) async {
    state = SpeechSessionState.initializing;
    partialText = '';
    finalText = '';
    errorMessage = null;
    startedAt = DateTime.now();
    _notify();

    try {
      final available = await provider.isAvailable(languageCode: languageCode);
      if (!available) {
        state = SpeechSessionState.error;
        errorMessage = 'Speech recognition is not available for $languageCode';
        _notify();
        return;
      }

      state = SpeechSessionState.listening;
      _notify();

      await for (final result in provider.startListening(
        languageCode: languageCode,
        continuous: continuous,
      )) {
        if (result.isFinal) {
          finalText = result.text;
          state = SpeechSessionState.completed;
        } else {
          partialText = result.text;
          state = SpeechSessionState.listening;
        }
        _notify();
      }
    } catch (e) {
      state = SpeechSessionState.error;
      errorMessage = e.toString();
      _notify();
    }
  }

  Future<void> stop() async {
    state = SpeechSessionState.processing;
    _notify();
    await provider.stopListening();
  }

  Future<void> cancel() async {
    await provider.cancel();
    state = SpeechSessionState.cancelled;
    _notify();
  }

  void dispose() {
    _controller.close();
  }
}
