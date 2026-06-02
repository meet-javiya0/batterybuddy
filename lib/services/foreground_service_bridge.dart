import 'dart:async';
import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

/// Dart-side bridge to the native Android [BatteryForegroundService].
///
/// Provides a clean API for starting/stopping the foreground service,
/// dismissing alerts, checking service state, and receiving alert
/// intents from the native side (when the app is opened via a
/// full-screen notification intent).
///
/// Usage:
/// ```dart
/// final bridge = ForegroundServiceBridge();
/// await bridge.init();
/// await bridge.startService();
/// bridge.alertStream.listen((data) { ... });
/// ```
class ForegroundServiceBridge {
  /// The MethodChannel used to communicate with native code.
  static const channel = MethodChannel('com.batterybuddy/foreground_svc');

  final StreamController<Map<String, dynamic>> _alertController =
      StreamController<Map<String, dynamic>>.broadcast();

  /// Stream of alert events fired from the native side.
  ///
  /// Events are received when the app is launched or brought to the
  /// foreground via a full-screen notification intent from the
  /// foreground service (e.g., when the charging threshold is reached
  /// while the screen is off).
  Stream<Map<String, dynamic>> get alertStream => _alertController.stream;

  /// Initialize the bridge and set up the method call handler for
  /// receiving callbacks from the native side.
  ///
  /// Must be called before [alertStream] can receive events.
  Future<void> init() async {
    channel.setMethodCallHandler((call) async {
      if (call.method == 'onAlertFromNotification') {
        final args = Map<String, dynamic>.from(call.arguments as Map);
        _alertController.add(args);
      }
    });
  }

  /// Start the foreground service for battery monitoring.
  ///
  /// Returns `true` if the service was started successfully, `false`
  /// if an error occurred (e.g., permission denied).
  Future<bool> startService() async {
    try {
      await channel.invokeMethod('startService');
      return true;
    } on PlatformException catch (e) {
      debugPrint('Failed to start foreground service: $e');
      return false;
    }
  }

  /// Stop the foreground service.
  ///
  /// Returns `true` if the service was stopped successfully.
  Future<bool> stopService() async {
    try {
      await channel.invokeMethod('stopService');
      return true;
    } on PlatformException catch (e) {
      debugPrint('Failed to stop foreground service: $e');
      return false;
    }
  }

  /// Dismiss the current alert notification shown by the foreground service.
  ///
  /// Returns `true` if the alert was dismissed successfully.
  Future<bool> dismissAlert() async {
    try {
      await channel.invokeMethod('dismissAlert');
      return true;
    } on PlatformException catch (e) {
      debugPrint('Failed to dismiss alert: $e');
      return false;
    }
  }

  /// Check if the foreground service is currently running.
  ///
  /// Returns `true` if the service is running, `false` otherwise
  /// (or if the check failed).
  Future<bool> isServiceRunning() async {
    try {
      final result = await channel.invokeMethod<bool>('isServiceRunning');
      return result ?? false;
    } on PlatformException catch (e) {
      debugPrint('Failed to check service status: $e');
      return false;
    }
  }

  /// Check if the alert has already been fired this charging session.
  ///
  /// Returns `true` if the alert has been fired (and not yet reset by
  /// unplugging), `false` otherwise.
  Future<bool> getAlertFiredState() async {
    try {
      final result = await channel.invokeMethod<bool>('getAlertFiredState');
      return result ?? false;
    } on PlatformException catch (e) {
      debugPrint('Failed to get alert state: $e');
      return false;
    }
  }

  /// Check if the POST_NOTIFICATIONS permission has been granted (API 33+).
  ///
  /// Returns `true` if already granted or if running on API < 33
  /// (where the permission is implicitly granted).
  Future<bool> checkNotificationPermission() async {
    try {
      final result = await channel.invokeMethod<bool>('checkNotificationPermission');
      return result ?? true;
    } on PlatformException catch (_) {
      return true; // Assume granted on error
    }
  }

  /// Request the POST_NOTIFICATIONS permission (API 33+).
  ///
  /// Returns `true` if the permission was granted, `false` if denied,
  /// or `"need_rationale"` if the permission was previously denied and
  /// the app should show an in-app explanation before re-requesting.
  /// Shows the system permission dialog to the user.
  Future<dynamic> requestNotificationPermission() async {
    try {
      final result = await channel.invokeMethod('requestNotificationPermission');
      return result ?? false;
    } on PlatformException catch (_) {
      return false;
    }
  }

  /// Check if the USE_FULL_SCREEN_INTENT permission has been granted (API 34+).
  ///
  /// Returns `true` if already granted or if running on API < 34
  /// (where the permission is implicitly granted).
  Future<bool> checkFullScreenIntentPermission() async {
    try {
      final result = await channel.invokeMethod<bool>('checkFullScreenIntentPermission');
      return result ?? true;
    } on PlatformException catch (_) {
      return true; // Assume granted on error
    }
  }

  /// Request the USE_FULL_SCREEN_INTENT permission (API 34+).
  ///
  /// Returns `true` if the permission was granted, `false` if denied.
  /// Shows the system permission dialog to the user.
  Future<bool> requestFullScreenIntentPermission() async {
    try {
      final result = await channel.invokeMethod<bool>('requestFullScreenIntentPermission');
      return result ?? false;
    } on PlatformException catch (_) {
      return false;
    }
  }

  /// Dispose of the bridge, closing the alert stream.
  ///
  /// Call this when the bridge is no longer needed (e.g., in
  /// [State.dispose]).
  void dispose() {
    _alertController.close();
  }
}
