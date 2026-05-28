# Flutter
-keep class io.flutter.** { *; }
-keep class io.flutter.plugins.** { *; }
-dontwarn io.flutter.**

# Battery Buddy native channel
-keep class com.example.batterybuddy.** { *; }

# battery_plus plugin
-keep class dev.fluttercommunity.plus.battery.** { *; }

# shared_preferences
-keep class io.flutter.plugins.sharedpreferences.** { *; }

# go_router / Flutter navigation
-keep class androidx.navigation.** { *; }

# Kotlin coroutines
-dontwarn kotlinx.coroutines.**
-keep class kotlinx.coroutines.** { *; }

# Keep enums intact
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Suppress warnings for unused optional dependencies
-dontwarn com.stripe.**