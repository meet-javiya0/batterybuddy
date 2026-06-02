import 'dart:async';

import 'package:flutter/services.dart';

import '../../core/app_export.dart';
import '../../main.dart' show foregroundBridge;
import './widgets/alert_hero_widget.dart';
import './widgets/alert_session_summary_widget.dart';
import './widgets/stop_alert_button_widget.dart';

class AlertScreen extends StatefulWidget {
  final int thresholdReached;
  final int sessionDurationSeconds;
  final int startPercent;
  final double avgTemperature;

  const AlertScreen({
    required this.thresholdReached,
    required this.sessionDurationSeconds,
    required this.startPercent,
    required this.avgTemperature,
    super.key,
  });

  @override
  State<AlertScreen> createState() => _AlertScreenState();
}

class _AlertScreenState extends State<AlertScreen> {
  static const _soundChannel = MethodChannel('com.batterybuddy/alert_sound');
  final ForegroundServiceBridge _foregroundBridge = foregroundBridge;

  Timer? _alertTimer;
  int _alertElapsedSeconds = 0;
  bool _alertStopped = false;

  @override
  void initState() {
    super.initState();
    _startAlertSequence();
  }

  Future<void> _playAlertSound() async {
    try {
      await _soundChannel.invokeMethod('playAlarm');
    } catch (_) {}
  }

  Future<void> _stopAlertSound() async {
    try {
      await _soundChannel.invokeMethod('stopAlarm');
    } catch (_) {}
  }

  void _startAlertSequence() {
    _playAlertSound();

    _alertTimer = Timer.periodic(const Duration(seconds: 1), (_) {
      if (!mounted || _alertStopped) return;
      setState(() => _alertElapsedSeconds++);

      // Vibrate every 2 seconds
      if (_alertElapsedSeconds % 2 == 0) {
        HapticFeedback.heavyImpact();
      }

      // Auto-stop after 30 seconds
      if (_alertElapsedSeconds >= 30) {
        _stopAlert();
      }
    });
  }

  void _stopAlert() {
    if (_alertStopped) return;
    setState(() => _alertStopped = true);
    _alertTimer?.cancel();
    _stopAlertSound();
    _foregroundBridge.dismissAlert();
    HapticFeedback.mediumImpact();
  }

  void _dismissAlert() {
    _stopAlert();
    if (context.canPop()) {
      context.pop();
    } else {
      context.go(AppRoutes.homeDashboardScreen);
    }
  }

  @override
  void dispose() {
    _alertTimer?.cancel();
    _stopAlertSound();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final isTablet = MediaQuery.of(context).size.width >= 600;

    return Scaffold(
      backgroundColor: AppTheme.backgroundDark,
      body: SafeArea(
        child: Stack(
          children: [
            // Static red tint when alert active (no animation)
            if (!_alertStopped)
              Container(color: AppTheme.alertRed.withAlpha(20)),
            Center(
              child: ConstrainedBox(
                constraints: BoxConstraints(
                  maxWidth: isTablet ? 480 : double.infinity,
                ),
                child: Column(
                  children: [
                    // App bar row
                    Padding(
                      padding: const EdgeInsets.fromLTRB(20, 16, 20, 0),
                      child: Row(
                        children: [
                          if (_alertStopped)
                            GestureDetector(
                              onTap: _dismissAlert,
                              child: Container(
                                width: 36,
                                height: 36,
                                decoration: BoxDecoration(
                                  color: AppTheme.surfaceVariantDark,
                                  borderRadius: BorderRadius.circular(8),
                                  border: Border.all(
                                    color: AppTheme.outlineDark,
                                  ),
                                ),
                                child: CustomIconWidget(
                                  iconName: 'arrow_back',
                                  color: AppTheme.textSecondary,
                                  size: 18,
                                ),
                              ),
                            ),
                          const Spacer(),
                          Container(
                            padding: const EdgeInsets.symmetric(
                              horizontal: 10,
                              vertical: 4,
                            ),
                            decoration: BoxDecoration(
                              color: _alertStopped
                                  ? AppTheme.primaryContainer
                                  : AppTheme.alertRedContainer,
                              borderRadius: BorderRadius.circular(6),
                            ),
                            child: Text(
                              _alertStopped ? 'ALERT STOPPED' : 'ALERT FIRING',
                              style: theme.textTheme.labelSmall?.copyWith(
                                color: _alertStopped
                                    ? AppTheme.primary
                                    : AppTheme.alertRed,
                                fontWeight: FontWeight.w700,
                                letterSpacing: 1,
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),

                    const Spacer(),

                    // Hero alert section (no pulse animation)
                    AlertHeroWidget(
                      thresholdReached: widget.thresholdReached,
                      alertElapsedSeconds: _alertElapsedSeconds,
                      alertStopped: _alertStopped,
                      pulseScale: null,
                    ),

                    const Spacer(),

                    // Session summary cards
                    Padding(
                      padding: const EdgeInsets.symmetric(horizontal: 20),
                      child: AlertSessionSummaryWidget(
                        startPercent: widget.startPercent,
                        thresholdReached: widget.thresholdReached,
                        sessionDurationSeconds: widget.sessionDurationSeconds,
                        avgTemperature: widget.avgTemperature,
                      ),
                    ),

                    const SizedBox(height: 24),

                    // Stop / Dismiss button
                    Padding(
                      padding: const EdgeInsets.fromLTRB(20, 0, 20, 24),
                      child: StopAlertButtonWidget(
                        alertStopped: _alertStopped,
                        onStop: _stopAlert,
                        onDismiss: _dismissAlert,
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
