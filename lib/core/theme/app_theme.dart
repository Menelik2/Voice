import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';

class AppColors {
  AppColors._();

  static const Color ethiopianGreen = Color(0xFF078930);
  static const Color ethiopianYellow = Color(0xFFFCDD09);
  static const Color ethiopianRed = Color(0xFFDA121A);
  static const Color deepGreen = Color(0xFF0A5C2E);
  static const Color softGold = Color(0xFFC9912F);

  static const Color charcoal = Color(0xFF1C1917);
  static const Color darkSurface = Color(0xFF292524);
  static const Color lightSurface = Color(0xFFFAF7F2);
  static const Color ivory = Color(0xFFFFFBF5);
  static const Color mutedGray = Color(0xFF78716C);

  static const Color keyBackgroundLight = Color(0xFFFFFFFF);
  static const Color keyBackgroundDark = Color(0xFF3F3A36);
  static const Color micIdle = Color(0xFF0A5C2E);
  static const Color micListening = Color(0xFFDA121A);
  static const Color micProcessing = Color(0xFFC9912F);
}

class AppTheme {
  AppTheme._();

  static ThemeData get light {
    final base = ThemeData.light(useMaterial3: true);
    return base.copyWith(
      colorScheme: ColorScheme.fromSeed(
        seedColor: AppColors.ethiopianGreen,
        brightness: Brightness.light,
        primary: AppColors.deepGreen,
        secondary: AppColors.softGold,
        surface: AppColors.ivory,
        error: AppColors.ethiopianRed,
      ),
      scaffoldBackgroundColor: AppColors.lightSurface,
      textTheme: _textTheme(base.textTheme, Brightness.light),
      appBarTheme: const AppBarTheme(
        centerTitle: true,
        elevation: 0,
        backgroundColor: AppColors.ivory,
        foregroundColor: AppColors.charcoal,
      ),
      elevatedButtonTheme: ElevatedButtonThemeData(
        style: ElevatedButton.styleFrom(
          backgroundColor: AppColors.deepGreen,
          foregroundColor: Colors.white,
          padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 14),
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
        ),
      ),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(
          backgroundColor: AppColors.deepGreen,
          foregroundColor: Colors.white,
          padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 14),
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
        ),
      ),
      cardTheme: CardTheme(
        elevation: 0,
        color: Colors.white,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
      ),
    );
  }

  static ThemeData get dark {
    final base = ThemeData.dark(useMaterial3: true);
    return base.copyWith(
      colorScheme: ColorScheme.fromSeed(
        seedColor: AppColors.ethiopianGreen,
        brightness: Brightness.dark,
        primary: AppColors.ethiopianGreen,
        secondary: AppColors.softGold,
        surface: AppColors.darkSurface,
        error: AppColors.ethiopianRed,
      ),
      scaffoldBackgroundColor: AppColors.charcoal,
      textTheme: _textTheme(base.textTheme, Brightness.dark),
      appBarTheme: const AppBarTheme(
        centerTitle: true,
        elevation: 0,
        backgroundColor: AppColors.charcoal,
        foregroundColor: AppColors.ivory,
      ),
      elevatedButtonTheme: ElevatedButtonThemeData(
        style: ElevatedButton.styleFrom(
          backgroundColor: AppColors.ethiopianGreen,
          foregroundColor: Colors.white,
          padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 14),
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
        ),
      ),
      cardTheme: CardTheme(
        elevation: 0,
        color: AppColors.darkSurface,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
      ),
    );
  }

  static TextTheme _textTheme(TextTheme base, Brightness brightness) {
    final color =
        brightness == Brightness.light ? AppColors.charcoal : AppColors.ivory;
    return GoogleFonts.notoSansEthiopicTextTheme(base).apply(
      bodyColor: color,
      displayColor: color,
    );
  }
}
