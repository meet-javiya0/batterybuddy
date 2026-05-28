import 'dart:async';
import 'package:battery_plus/battery_plus.dart';
import 'package:flutter/services.dart';

/// Holds all real-time battery data read from the device.
class BatteryData {
  final int percent;
  final bool isCharging;
  final double temperatureC;
  final int voltageMv;
  final String health;
  final int currentMa; // charging current in mA
  final int cycleCount; // -1 if unavailable (API < 34)

  const BatteryData({
    required this.percent,
    required this.isCharging,
    required this.temperatureC,
    required this.voltageMv,
    required this.health,
    required this.currentMa,
    required this.cycleCount,
  });

  /// Estimated charging speed in Watts: P = V * I
  double get chargingSpeedW {
    if (!isCharging || currentMa <= 0 || voltageMv <= 0) return 0.0;
    return (voltageMv / 1000.0) * (currentMa / 1000.0);
  }

  BatteryData copyWith({
    int? percent,
    bool? isCharging,
    double? temperatureC,
    int? voltageMv,
    String? health,
    int? currentMa,
    int? cycleCount,
  }) {
    return BatteryData(
      percent: percent ?? this.percent,
      isCharging: isCharging ?? this.isCharging,
      temperatureC: temperatureC ?? this.temperatureC,
      voltageMv: voltageMv ?? this.voltageMv,
      health: health ?? this.health,
      currentMa: currentMa ?? this.currentMa,
      cycleCount: cycleCount ?? this.cycleCount,
    );
  }
}

/// Service that reads real battery data from the device.
/// Uses battery_plus for level/state and a platform channel for
/// temperature, voltage, health, current, and cycle count.
class BatteryService {
  static const _channel = MethodChannel('com.batterybuddy/battery_info');

  final Battery _battery = Battery();
  final _controller = StreamController<BatteryData>.broadcast();

  BatteryData _current = const BatteryData(
    percent: 0,
    isCharging: false,
    temperatureC: 0,
    voltageMv: 0,
    health: 'Unknown',
    currentMa: 0,
    cycleCount: -1,
  );

  int _androidSdkVersion = 0;

  StreamSubscription<BatteryState>? _stateSub;
  Timer? _pollTimer;

  Stream<BatteryData> get stream => _controller.stream;
  BatteryData get current => _current;
  int get androidSdkVersion => _androidSdkVersion;

  /// Start listening to battery changes.
  Future<void> start() async {
    // Fetch Android SDK version once
    try {
      final sdk = await _channel.invokeMethod<int>('getAndroidSdkVersion');
      _androidSdkVersion = sdk ?? 0;
    } catch (_) {
      _androidSdkVersion = 0;
    }

    // Initial read
    await _refresh();

    // Listen to charging state changes (fires when plug/unplug)
    _stateSub = _battery.onBatteryStateChanged.listen((_) async {
      await _refresh();
    });

    // Poll every 15 seconds for level + detail updates
    _pollTimer = Timer.periodic(const Duration(seconds: 15), (_) async {
      await _refresh();
    });
  }

  Future<void> _refresh() async {
    try {
      final level = await _battery.batteryLevel;
      final state = await _battery.batteryState;
      final isCharging =
          state == BatteryState.charging || state == BatteryState.full;

      // Read extended info via platform channel
      Map<String, dynamic> details = {};
      try {
        final raw = await _channel.invokeMethod<Map>('getBatteryDetails');
        if (raw != null) {
          details = Map<String, dynamic>.from(raw);
        }
      } catch (_) {
        // Platform channel unavailable (e.g. web/iOS) — use defaults
      }

      final tempTenths = (details['temperatureTenths'] as int?) ?? 0;
      final voltageMv = (details['voltageMv'] as int?) ?? 0;
      final health = (details['health'] as String?) ?? 'Unknown';
      final currentMa = (details['currentMa'] as int?) ?? 0;
      final cycleCount = (details['cycleCount'] as int?) ?? -1;

      _current = BatteryData(
        percent: level,
        isCharging: isCharging,
        temperatureC: tempTenths / 10.0,
        voltageMv: voltageMv,
        health: health,
        currentMa: currentMa,
        cycleCount: cycleCount,
      );

      if (!_controller.isClosed) {
        _controller.add(_current);
      }
    } catch (_) {
      // Silently ignore errors — keep last known state
    }
  }

  void dispose() {
    _stateSub?.cancel();
    _pollTimer?.cancel();
    _controller.close();
  }
}
