import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';

class AppTheme {
  // THEME LOCK: dark — source: explicit user requirement (AMOLED dark only)
  // Scaffold.backgroundColor = AppTheme.backgroundDark — ALL screens

  // Brand colors
  static const Color primary = Color(0xFF00E5A0);
  static const Color primaryDim = Color(0xFF00B87A);
  static const Color primaryContainer = Color(0xFF003D2A);

  static const Color alertRed = Color(0xFFFF4444);
  static const Color alertRedContainer = Color(0xFF3D0000);
  static const Color warning = Color(0xFFFFB300);
  static const Color warningContainer = Color(0xFF3D2A00);
  static const Color success = Color(0xFF00E5A0);

  // AMOLED dark surfaces
  static const Color backgroundDark = Color(0xFF000000);
  static const Color surfaceDark = Color(0xFF111111);
  static const Color surfaceVariantDark = Color(0xFF1A1A1A);
  static const Color cardDark = Color(0xFF161616);
  static const Color outlineDark = Color(0xFF2A2A2A);
  static const Color outlineVariantDark = Color(0xFF1E1E1E);

  // Text
  static const Color textPrimary = Color(0xFFEEEEEE);
  static const Color textSecondary = Color(0xFF888888);
  static const Color textMuted = Color(0xFF555555);

  static ThemeData get lightTheme => darkTheme; // AMOLED only app

  static ThemeData get darkTheme => ThemeData(
    useMaterial3: true,
    brightness: Brightness.dark,
    colorScheme: const ColorScheme.dark(
      primary: primary,
      onPrimary: Color(0xFF003D2A),
      primaryContainer: primaryContainer,
      onPrimaryContainer: primary,
      secondary: Color(0xFF00B87A),
      onSecondary: Color(0xFF000000),
      surface: surfaceDark,
      onSurface: textPrimary,
      surfaceContainerHighest: surfaceVariantDark,
      onSurfaceVariant: textSecondary,
      error: alertRed,
      onError: Color(0xFFFFFFFF),
      outline: outlineDark,
      outlineVariant: outlineVariantDark,
      inverseSurface: Color(0xFFEEEEEE),
      onInverseSurface: Color(0xFF111111),
    ),
    scaffoldBackgroundColor: backgroundDark,
    textTheme: GoogleFonts.ibmPlexSansTextTheme(
      const TextTheme(
        displayLarge: TextStyle(
          fontSize: 57,
          fontWeight: FontWeight.w700,
          color: textPrimary,
          letterSpacing: -1,
        ),
        displayMedium: TextStyle(
          fontSize: 45,
          fontWeight: FontWeight.w700,
          color: textPrimary,
          letterSpacing: -0.5,
        ),
        displaySmall: TextStyle(
          fontSize: 36,
          fontWeight: FontWeight.w600,
          color: textPrimary,
        ),
        headlineLarge: TextStyle(
          fontSize: 32,
          fontWeight: FontWeight.w600,
          color: textPrimary,
        ),
        headlineMedium: TextStyle(
          fontSize: 28,
          fontWeight: FontWeight.w600,
          color: textPrimary,
        ),
        headlineSmall: TextStyle(
          fontSize: 24,
          fontWeight: FontWeight.w600,
          color: textPrimary,
        ),
        titleLarge: TextStyle(
          fontSize: 22,
          fontWeight: FontWeight.w600,
          color: textPrimary,
        ),
        titleMedium: TextStyle(
          fontSize: 16,
          fontWeight: FontWeight.w500,
          color: textPrimary,
          letterSpacing: 0.1,
        ),
        titleSmall: TextStyle(
          fontSize: 14,
          fontWeight: FontWeight.w500,
          color: textPrimary,
          letterSpacing: 0.1,
        ),
        bodyLarge: TextStyle(
          fontSize: 16,
          fontWeight: FontWeight.w400,
          color: textPrimary,
        ),
        bodyMedium: TextStyle(
          fontSize: 14,
          fontWeight: FontWeight.w400,
          color: textPrimary,
        ),
        bodySmall: TextStyle(
          fontSize: 12,
          fontWeight: FontWeight.w400,
          color: textSecondary,
        ),
        labelLarge: TextStyle(
          fontSize: 14,
          fontWeight: FontWeight.w600,
          color: textPrimary,
          letterSpacing: 0.1,
        ),
        labelMedium: TextStyle(
          fontSize: 12,
          fontWeight: FontWeight.w500,
          color: textSecondary,
          letterSpacing: 0.5,
        ),
        labelSmall: TextStyle(
          fontSize: 11,
          fontWeight: FontWeight.w500,
          color: textMuted,
          letterSpacing: 0.5,
        ),
      ),
    ),
    appBarTheme: AppBarThemeData(
      backgroundColor: backgroundDark,
      elevation: 0,
      scrolledUnderElevation: 0,
      centerTitle: true,
      titleTextStyle: GoogleFonts.ibmPlexSans(
        fontSize: 16,
        fontWeight: FontWeight.w600,
        color: textPrimary,
        letterSpacing: 0.2,
      ),
      iconTheme: const IconThemeData(color: textPrimary, size: 22),
    ),
    cardTheme: const CardThemeData(
      color: cardDark,
      elevation: 0,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.all(Radius.circular(12)),
        side: BorderSide(color: outlineDark, width: 1),
      ),
    ),
    dividerTheme: const DividerThemeData(
      color: outlineDark,
      thickness: 1,
      space: 1,
    ),
    switchTheme: SwitchThemeData(
      thumbColor: WidgetStateProperty.resolveWith((states) {
        if (states.contains(WidgetState.selected)) return primary;
        return textMuted;
      }),
      trackColor: WidgetStateProperty.resolveWith((states) {
        if (states.contains(WidgetState.selected)) {
          return primaryContainer;
        }
        return surfaceVariantDark;
      }),
      trackOutlineColor: WidgetStateProperty.resolveWith((states) {
        if (states.contains(WidgetState.selected)) return primary;
        return outlineDark;
      }),
    ),
    sliderTheme: SliderThemeData(
      activeTrackColor: primary,
      inactiveTrackColor: outlineDark,
      thumbColor: primary,
      overlayColor: primary.withAlpha(31),
      valueIndicatorColor: primaryContainer,
      valueIndicatorTextStyle: GoogleFonts.ibmPlexMono(
        fontSize: 13,
        fontWeight: FontWeight.w600,
        color: primary,
      ),
    ),
    inputDecorationTheme: InputDecorationThemeData(
      filled: false,
      enabledBorder: const UnderlineInputBorder(
        borderSide: BorderSide(color: outlineDark, width: 1),
      ),
      focusedBorder: const UnderlineInputBorder(
        borderSide: BorderSide(color: primary, width: 1.5),
      ),
      labelStyle: GoogleFonts.ibmPlexSans(fontSize: 13, color: textSecondary),
      hintStyle: GoogleFonts.ibmPlexSans(fontSize: 14, color: textMuted),
      contentPadding: const EdgeInsets.symmetric(vertical: 8, horizontal: 0),
    ),
    navigationBarTheme: NavigationBarThemeData(
      backgroundColor: surfaceDark,
      indicatorColor: Colors.transparent,
      labelTextStyle: WidgetStateProperty.all(
        GoogleFonts.ibmPlexSans(
          fontSize: 11,
          fontWeight: FontWeight.w500,
          color: textMuted,
        ),
      ),
    ),
    filledButtonTheme: FilledButtonThemeData(
      style: FilledButton.styleFrom(
        backgroundColor: primary,
        foregroundColor: const Color(0xFF003D2A),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
        textStyle: GoogleFonts.ibmPlexSans(
          fontSize: 15,
          fontWeight: FontWeight.w600,
        ),
        padding: const EdgeInsets.symmetric(vertical: 14, horizontal: 24),
      ),
    ),
    outlinedButtonTheme: OutlinedButtonThemeData(
      style: OutlinedButton.styleFrom(
        foregroundColor: primary,
        side: const BorderSide(color: outlineDark, width: 1),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
        textStyle: GoogleFonts.ibmPlexSans(
          fontSize: 15,
          fontWeight: FontWeight.w500,
        ),
        padding: const EdgeInsets.symmetric(vertical: 14, horizontal: 24),
      ),
    ),
  );
}
