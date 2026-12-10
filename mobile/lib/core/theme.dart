import 'package:material_ui/material_ui.dart';

class KColors {
  static const greenDark = Color(0xFF1B5E20);
  static const green = Color(0xFF2E7D32);
  static const wheat = Color(0xFFF2B01E);
  static const cream = Color(0xFFFFF8E7);
  static const soil = Color(0xFF5D4037);
  static const sky = Color(0xFF0277BD);
}

ThemeData buildTheme() {
  OutlineInputBorder border(Color c, [double w = 1]) => OutlineInputBorder(
        borderRadius: BorderRadius.circular(16),
        borderSide: BorderSide(color: c, width: w),
      );
  const line = Color(0xFFE0D8C3);

  return ThemeData(
    useMaterial3: true,
    fontFamily: 'Mukta',
    colorScheme: ColorScheme.fromSeed(
      seedColor: KColors.green,
      primary: KColors.green,
      secondary: KColors.wheat,
    ),
    scaffoldBackgroundColor: KColors.cream,
    appBarTheme: const AppBarTheme(
      backgroundColor: KColors.green,
      foregroundColor: Colors.white,
      centerTitle: true,
      elevation: 0,
    ),
    elevatedButtonTheme: ElevatedButtonThemeData(
      style: ElevatedButton.styleFrom(
        backgroundColor: KColors.green,
        foregroundColor: Colors.white,
        minimumSize: const Size.fromHeight(56),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
        textStyle: const TextStyle(fontSize: 18, fontWeight: FontWeight.w700),
      ),
    ),
    inputDecorationTheme: InputDecorationTheme(
      filled: true,
      fillColor: Colors.white,
      contentPadding:
          const EdgeInsets.symmetric(horizontal: 16, vertical: 18),
      border: border(line),
      enabledBorder: border(line),
      focusedBorder: border(KColors.green, 2),
      errorBorder: border(Colors.red.shade400),
      focusedErrorBorder: border(Colors.red.shade400, 2),
    ),
    snackBarTheme: SnackBarThemeData(
      behavior: SnackBarBehavior.floating,
      backgroundColor: KColors.soil,
      contentTextStyle: const TextStyle(fontSize: 16, color: Colors.white),
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
    ),
  );
}