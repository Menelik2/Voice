/// Smart post-processing for Amharic (Ge'ez) speech recognition output.
/// Follows Unicode Ethiopic standards (U+1200–U+137F) and modern Amharic orthography.
class AmharicTextProcessor {
  /// Main entry after every final recognition result.
  String process(String raw, {String languageCode = 'am-ET'}) {
    if (raw.trim().isEmpty) return raw;

    var text = raw.trim();

    text = _normalizeWhitespace(text);
    text = _collapseObviousRepeats(text);

    if (languageCode.startsWith('am')) {
      text = _applyAmharicPunctuation(text);
      text = _normalizeEthiopicPunctuation(text);
    } else {
      text = _applyEnglishPunctuation(text);
    }

    text = _fixPunctuationSpacing(text);
    return text.trim();
  }

  String _normalizeWhitespace(String text) {
    return text
        .replaceAll(RegExp(r'\s+'), ' ')
        .replaceAll(RegExp(r'\s+([።፣፤፥፦፧፨?!.])'), r'$1')
        .trim();
  }

  /// Collapse consecutive identical words (common ASR artifact).
  String _collapseObviousRepeats(String text) {
    final words = text.split(' ');
    if (words.length < 2) return text;
    final result = <String>[];
    String? previous;
    for (final w in words) {
      if (w != previous) {
        result.add(w);
        previous = w;
      }
    }
    return result.join(' ');
  }

  /// Prefer official Ethiopic punctuation (Unicode U+1362 etc.).
  String _applyAmharicPunctuation(String text) {
    if (text.endsWith('።') ||
        text.endsWith('.') ||
        text.endsWith('?') ||
        text.endsWith('!') ||
        text.endsWith('፧')) {
      return text;
    }

    const questionMarkers = [
      'እንዴት', 'ምን', 'ማን', 'የት', 'መቼ', 'ለምን', 'እንዴ', 'ውይ', 'አይደለም',
    ];
    final isQuestion = questionMarkers.any((m) => text.contains(m));
    if (isQuestion) return '$text?';

    // Default: Ethiopic full stop (U+1362)
    return '$text።';
  }

  /// Convert common Latin punctuation that ASR may emit into Ethiopic equivalents.
  String _normalizeEthiopicPunctuation(String text) {
    return text
        .replaceAllMapped(RegExp(r'([\u1200-\u137F])\s*\.'), (m) => '${m[1]}።')
        .replaceAllMapped(RegExp(r'([\u1200-\u137F])\s*,'), (m) => '${m[1]}፣')
        .replaceAll(RegExp(r'።+'), '።')
        .replaceAll(RegExp(r'፣+'), '፣');
  }

  String _applyEnglishPunctuation(String text) {
    if (text.endsWith('.') || text.endsWith('?') || text.endsWith('!')) {
      return text;
    }
    final first = text.split(' ').first.toLowerCase();
    const questionWords = [
      'what', 'where', 'when', 'why', 'how', 'who', 'which',
      'is', 'are', 'do', 'does', 'did', 'can', 'could', 'would',
    ];
    if (questionWords.contains(first)) return '$text?';
    return '$text.';
  }

  String _fixPunctuationSpacing(String text) {
    return text
        .replaceAll(RegExp(r'\s+([።፣፤፥፦፧፨?!.])'), r'$1')
        .replaceAll(RegExp(r'([።])\s*'), r'$1 ')
        .replaceAll(RegExp(r'\s{2,}'), ' ')
        .trim();
  }

  /// Apply user personal dictionary (whole-word replacement only).
  String applyPersonalDictionary(String text, Map<String, String> dictionary) {
    var result = text;
    for (final entry in dictionary.entries) {
      result = result.replaceAllMapped(
        RegExp(r'(?:^|\s)' + RegExp.escape(entry.key) + r'(?=\s|$|።|፣|\.|,)'),
        (m) {
          final prefix = m.group(0)!.startsWith(' ') ? ' ' : '';
          return '$prefix${entry.value}';
        },
      );
    }
    return result;
  }
}
