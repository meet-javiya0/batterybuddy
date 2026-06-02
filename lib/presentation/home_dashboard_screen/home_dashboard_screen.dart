import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../../core/app_export.dart';
import '../../main.dart' show foregroundBridge;
import '../../services/battery_service.dart';
import './widgets/battery_arc_widget.dart';
import './widgets/charging_stats_row_widget.dart';
import './widgets/monitoring_toggle_widget.dart';
import './widgets/quick_stat_cards_widget.dart';
import './widgets/session_info_widget.dart';

class HomeDashboardScreen extends StatefulWidget {
  const HomeDashboardScreen({super.key});

  @override
  State<HomeDashboardScreen> createState() => _HomeDashboardScreenState();
}

class _HomeDashboardScreenState extends State<HomeDashboardScreen>
    with TickerProviderStateMixin {
  // ── Real battery service ──────────────────────────────────────────────────
  final BatteryService _batteryService = BatteryService();
  StreamSubscription<BatteryData>? _batterySub;

  // ── Foreground service bridge (native monitoring) ─────────────────────────
  // Uses the shared instance from main.dart (initialized early for cold-start
  // alert handling).
  final ForegroundServiceBridge _foregroundBridge = foregroundBridge;
  StreamSubscription<Map<String, dynamic>>? _alertFromNotifSub;

  // ── Live state (populated from device) ───────────────────────────────────
  int _batteryPercent = 0;
  bool _isCharging = false;
  double _temperature = 0.0;
  double _chargingSpeedW = 0.0;
  String _batteryHealth = 'Unknown';
  int _voltage = 0; // mV
  int _cycleCount = -1;
  int _androidSdkVersion = 0;

  // ── Foreground service guard ───────────────────────────────────────────────
  bool _foregroundServiceRunning = false;

  // ── Session tracking ──────────────────────────────────────────────────────
  bool _isMonitoring = true;
  int _sessionSeconds = 0;
  int _sessionStartPercent = 0;
  int _alertThreshold = 80;
  bool _alertTriggered = false;
  bool _alertNavigating = false; // prevents double-navigation

  Timer? _sessionTimer;

  @override
  void initState() {
    super.initState();
    _listenForAlertFromNotification();
    _loadThreshold().then((_) {
      _startBatteryService();
    });
    // Restore service-running flag if native service was already active
    _foregroundBridge.isServiceRunning().then((running) {
      if (mounted) {
        setState(() {
          _foregroundServiceRunning = running;
        });
      }
    });
  }

  Future<void> _loadThreshold() async {
    final prefs = await SharedPreferences.getInstance();
    if (mounted) {
      setState(() {
        _alertThreshold = prefs.getInt('alertThreshold') ?? 80;
      });
    }
  }

  /// Request necessary permissions and start the foreground service.
  ///
  /// On API 33+ requests POST_NOTIFICATIONS, on API 34+ also requests
  /// USE_FULL_SCREEN_INTENT. The service is started only if required
  /// permissions are granted (or not needed for the current API level).
  Future<void> _startForegroundServiceWithPermissions() async {
    // Request POST_NOTIFICATIONS (API 33+)
    if (!await _foregroundBridge.checkNotificationPermission()) {
      final result = await _foregroundBridge.requestNotificationPermission();
      if (result == 'need_rationale') {
        // Permission previously denied — show in-app explanation before re-requesting
        final bool? userWantsToRetry = await _showNotificationRationaleDialog();
        if (userWantsToRetry == true) {
          final retryResult = await _foregroundBridge.requestNotificationPermission();
          if (retryResult != true) {
            debugPrint('POST_NOTIFICATIONS permission denied after rationale — no persistent notification');
          }
        }
      } else if (result != true) {
        // Permission denied — monitoring works silently without notifications
        debugPrint('POST_NOTIFICATIONS permission denied — no persistent notification');
      }
    }

    // Request USE_FULL_SCREEN_INTENT (API 34+)
    if (!await _foregroundBridge.checkFullScreenIntentPermission()) {
      final granted = await _foregroundBridge.requestFullScreenIntentPermission();
      if (!granted) {
        debugPrint('USE_FULL_SCREEN_INTENT permission denied — no screen wake');
      }
    }

    // Start the service regardless of permission state.
    // Monitoring still works — only notifications/screen-wake degrade.
    await _foregroundBridge.startService();
    if (mounted) {
      setState(() {
        _foregroundServiceRunning = true;
      });
    }
  }

  /// Listen for alert events from the native foreground service.
  ///
  /// When the user taps on the full-screen notification (or it auto-opens),
  /// the native side sends an [onAlertFromNotification] event via the
  /// MethodChannel. This handler navigates to the alert screen.
  void _listenForAlertFromNotification() {
    _alertFromNotifSub = _foregroundBridge.alertStream.listen((alertData) {
      if (!mounted) return;
      setState(() {
        _alertTriggered = true;
        _alertNavigating = true;
      });
      _triggerAlert();
    });
  }

  void _startBatteryService() {
    _batteryService.start().then((_) {
      if (mounted) {
        setState(() {
          _androidSdkVersion = _batteryService.androidSdkVersion;
        });
      }
    });
    _batterySub = _batteryService.stream.listen((data) {
      if (!mounted) return;

      final wasCharging = _isCharging;
      final newCharging = data.isCharging;

      setState(() {
        _batteryPercent = data.percent;
        _isCharging = data.isCharging;
        _temperature = data.temperatureC;
        _chargingSpeedW = data.chargingSpeedW;
        _batteryHealth = data.health;
        _voltage = data.voltageMv;
        _cycleCount = data.cycleCount;
        _androidSdkVersion = _batteryService.androidSdkVersion;
      });

      // Start session when charger is plugged in
      if (!wasCharging && newCharging && _isMonitoring) {
        // Start native foreground service for background monitoring
        _startForegroundServiceWithPermissions();
        _resetSession(data.percent);
      }

      // Stop session timer when charger removed; also reset alert so it
      // can fire again next charging session
      if (wasCharging && !newCharging) {
        // Stop native foreground service — no need to monitor when not charging
        _foregroundBridge.stopService();
        if (mounted) {
          setState(() {
            _foregroundServiceRunning = false;
          });
        }
        _sessionTimer?.cancel();
        _alertTriggered = false;
        _alertNavigating = false;
      }

      _checkThreshold();
    });
  }

  void _resetSession(int startPercent) {
    _sessionTimer?.cancel();
    setState(() {
      _sessionSeconds = 0;
      _sessionStartPercent = startPercent;
      _alertTriggered = false;
      _alertNavigating = false;
    });
    _startSessionTimer();
  }

  void _startSessionTimer() {
    _sessionTimer = Timer.periodic(const Duration(seconds: 1), (_) {
      if (mounted && _isCharging) {
        setState(() => _sessionSeconds++);
      }
    });
  }

  void _checkThreshold() {
    // Skip Flutter-side alert when the native foreground service is running
    // to avoid duplicate alerts from both monitoring paths.
    if (_foregroundServiceRunning) return;

    if (_batteryPercent >= _alertThreshold &&
        _isMonitoring &&
        _isCharging &&
        !_alertTriggered &&
        !_alertNavigating) {
      _alertTriggered = true;
      _alertNavigating = true;
      _triggerAlert();
    }
  }

  void _triggerAlert() {
    HapticFeedback.heavyImpact();
    context
        .push(
          AppRoutes.alertScreen,
          extra: {
            'thresholdReached': _alertThreshold,
            'sessionDurationSeconds': _sessionSeconds,
            'startPercent': _sessionStartPercent,
            'avgTemperature': _temperature,
          },
        )
        .then((_) {
          // Called when alert screen is popped — clear navigating flag
          // but keep _alertTriggered = true so we don't re-fire this session
          if (mounted) {
            setState(() {
              _alertNavigating = false;
            });
          }
        });
  }

  /// Show an in-app dialog explaining why the notification permission is needed.
  /// Returns `true` if the user wants to retry, `false` otherwise.
  Future<bool> _showNotificationRationaleDialog() async {
    final result = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Notifications needed'),
        content: const Text(
          'BatteryBuddy needs notification permission to show a persistent '
          'monitoring notification and to wake the screen when your battery '
          'reaches the target charge level.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(context).pop(false),
            child: const Text('Skip'),
          ),
          TextButton(
            onPressed: () => Navigator.of(context).pop(true),
            child: const Text('Allow'),
          ),
        ],
      ),
    );
    return result ?? false;
  }

  void _toggleMonitoring() {
    setState(() {
      _isMonitoring = !_isMonitoring;
      if (!_isMonitoring) {
        // Stop both Dart polling and native foreground service
        _sessionTimer?.cancel();
        _foregroundBridge.stopService();
        _foregroundServiceRunning = false;
        // Don't reset _alertTriggered here — only reset on charger unplug
      } else if (_isCharging) {
        // Start both Dart polling and native foreground service
        _startSessionTimer();
        _startForegroundServiceWithPermissions();
      }
    });
    HapticFeedback.selectionClick();
  }

  @override
  void dispose() {
    _sessionTimer?.cancel();
    _batterySub?.cancel();
    _alertFromNotifSub?.cancel();
    _batteryService.dispose();
    _foregroundBridge.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final isTablet = MediaQuery.of(context).size.width >= 600;

    return Scaffold(
      backgroundColor: AppTheme.backgroundDark,
      body: SafeArea(
        child: Center(
          child: ConstrainedBox(
            constraints: BoxConstraints(
              maxWidth: isTablet ? 480 : double.infinity,
            ),
            child: CustomScrollView(
              slivers: [
                SliverToBoxAdapter(
                  child: Padding(
                    padding: const EdgeInsets.fromLTRB(20, 16, 20, 0),
                    child: _buildAppBar(theme),
                  ),
                ),
                SliverToBoxAdapter(
                  child: Padding(
                    padding: const EdgeInsets.fromLTRB(20, 24, 20, 0),
                    child: BatteryArcWidget(
                      batteryPercent: _batteryPercent,
                      isCharging: _isCharging,
                      alertThreshold: _alertThreshold,
                    ),
                  ),
                ),
                SliverToBoxAdapter(
                  child: Padding(
                    padding: const EdgeInsets.fromLTRB(20, 24, 20, 0),
                    child: ChargingStatsRowWidget(
                      temperature: _temperature,
                      chargingSpeedW: _chargingSpeedW,
                      voltage: _voltage,
                      isCharging: _isCharging,
                    ),
                  ),
                ),
                SliverToBoxAdapter(
                  child: Padding(
                    padding: const EdgeInsets.fromLTRB(20, 16, 20, 0),
                    child: SessionInfoWidget(
                      sessionSeconds: _sessionSeconds,
                      sessionStartPercent: _sessionStartPercent,
                      currentPercent: _batteryPercent,
                      isMonitoring: _isMonitoring,
                    ),
                  ),
                ),
                SliverToBoxAdapter(
                  child: Padding(
                    padding: const EdgeInsets.fromLTRB(0, 20, 0, 0),
                    child: QuickStatCardsWidget(
                      batteryHealth: _batteryHealth,
                      cycleCount: _cycleCount,
                      voltage: _voltage,
                      alertThreshold: _alertThreshold,
                      androidSdkVersion: _androidSdkVersion,
                    ),
                  ),
                ),
                SliverToBoxAdapter(
                  child: Padding(
                    padding: const EdgeInsets.fromLTRB(20, 20, 20, 20),
                    child: MonitoringToggleWidget(
                      isMonitoring: _isMonitoring,
                      isCharging: _isCharging,
                      onToggle: _toggleMonitoring,
                    ),
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }

  Widget _buildAppBar(ThemeData theme) {
    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceBetween,
      children: [
        Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              'BatteryBuddy',
              style: theme.textTheme.titleMedium?.copyWith(
                color: AppTheme.primary,
                fontWeight: FontWeight.w700,
                letterSpacing: 0.5,
              ),
            ),
            Text(
              _isCharging ? 'Charging active' : 'Not charging',
              style: theme.textTheme.bodySmall?.copyWith(
                color: _isCharging
                    ? AppTheme.primary.withAlpha(179)
                    : AppTheme.textMuted,
              ),
            ),
          ],
        ),
        Row(
          children: [
            if (_isMonitoring)
              Container(
                width: 8,
                height: 8,
                margin: const EdgeInsets.only(right: 10),
                decoration: BoxDecoration(
                  color: AppTheme.primary,
                  shape: BoxShape.circle,
                  boxShadow: [
                    BoxShadow(
                      color: AppTheme.primary.withAlpha(128),
                      blurRadius: 6,
                    ),
                  ],
                ),
              ),
            GestureDetector(
              onTap: () => context.go(AppRoutes.settingsScreen),
              child: Container(
                width: 38,
                height: 38,
                decoration: BoxDecoration(
                  color: AppTheme.surfaceVariantDark,
                  borderRadius: BorderRadius.circular(10),
                  border: Border.all(color: AppTheme.outlineDark),
                ),
                child: CustomIconWidget(
                  iconName: 'settings',
                  color: AppTheme.textSecondary,
                  size: 18,
                ),
              ),
            ),
          ],
        ),
      ],
    );
  }
}
