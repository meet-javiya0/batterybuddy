import 'package:flutter/services.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../../core/app_export.dart';
import './widgets/about_section_widget.dart';
import './widgets/alert_behavior_widget.dart';
import './widgets/settings_section_card_widget.dart';
import './widgets/temperature_alert_widget.dart';
import './widgets/threshold_slider_widget.dart';

class SettingsScreen extends StatefulWidget {
  const SettingsScreen({super.key});

  @override
  State<SettingsScreen> createState() => _SettingsScreenState();
}

class _SettingsScreenState extends State<SettingsScreen> {
  // TODO: Replace with Riverpod/Bloc SettingsNotifier + SharedPreferences repository for production

  int _alertThreshold = 80;
  bool _vibrationEnabled = true;
  bool _dndOverride = false;
  String _selectedTone = 'Default';
  bool _tempAlertEnabled = true;
  int _tempAlertThreshold = 42;
  bool _isSaving = false;

  final List<String> _alertTones = [
    'Default',
    'Alarm',
    'Beep',
    'Chime',
    'Buzz',
  ];

  @override
  void initState() {
    super.initState();
    _loadSettings();
  }

  Future<void> _loadSettings() async {
    final prefs = await SharedPreferences.getInstance();
    if (mounted) {
      setState(() {
        _alertThreshold = prefs.getInt('alertThreshold') ?? 80;
        _vibrationEnabled = prefs.getBool('vibrationEnabled') ?? true;
        _dndOverride = prefs.getBool('dndOverride') ?? false;
        _selectedTone = prefs.getString('alertTone') ?? 'Default';
        _tempAlertEnabled = prefs.getBool('tempAlertEnabled') ?? true;
        _tempAlertThreshold = prefs.getInt('tempAlertThreshold') ?? 42;
      });
    }
  }

  Future<void> _saveSettings() async {
    setState(() => _isSaving = true);
    HapticFeedback.selectionClick();

    final prefs = await SharedPreferences.getInstance();
    await prefs.setInt('alertThreshold', _alertThreshold);
    await prefs.setBool('vibrationEnabled', _vibrationEnabled);
    await prefs.setBool('dndOverride', _dndOverride);
    await prefs.setString('alertTone', _selectedTone);
    await prefs.setBool('tempAlertEnabled', _tempAlertEnabled);
    await prefs.setInt('tempAlertThreshold', _tempAlertThreshold);

    if (mounted) {
      setState(() => _isSaving = false);
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Row(
            children: [
              CustomIconWidget(
                iconName: 'check_circle',
                color: AppTheme.primary,
                size: 16,
              ),
              const SizedBox(width: 8),
              Text(
                'Settings saved',
                style: TextStyle(color: AppTheme.textPrimary, fontSize: 13),
              ),
            ],
          ),
          backgroundColor: AppTheme.surfaceVariantDark,
          behavior: SnackBarBehavior.floating,
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(8)),
          duration: const Duration(seconds: 2),
        ),
      );
    }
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
            child: Column(
              children: [
                // App bar
                Padding(
                  padding: const EdgeInsets.fromLTRB(20, 16, 20, 0),
                  child: Row(
                    children: [
                      GestureDetector(
                        onTap: () => context.go(AppRoutes.homeDashboardScreen),
                        child: Container(
                          width: 36,
                          height: 36,
                          decoration: BoxDecoration(
                            color: AppTheme.surfaceVariantDark,
                            borderRadius: BorderRadius.circular(8),
                            border: Border.all(color: AppTheme.outlineDark),
                          ),
                          child: CustomIconWidget(
                            iconName: 'arrow_back',
                            color: AppTheme.textSecondary,
                            size: 18,
                          ),
                        ),
                      ),
                      const SizedBox(width: 12),
                      Text(
                        'Settings',
                        style: theme.textTheme.titleMedium?.copyWith(
                          fontWeight: FontWeight.w700,
                          color: AppTheme.textPrimary,
                        ),
                      ),
                      const Spacer(),
                      GestureDetector(
                        onTap: _isSaving ? null : _saveSettings,
                        child: AnimatedContainer(
                          duration: const Duration(milliseconds: 200),
                          padding: const EdgeInsets.symmetric(
                            horizontal: 14,
                            vertical: 8,
                          ),
                          decoration: BoxDecoration(
                            color: _isSaving
                                ? AppTheme.surfaceVariantDark
                                : AppTheme.primaryContainer,
                            borderRadius: BorderRadius.circular(8),
                            border: Border.all(
                              color: _isSaving
                                  ? AppTheme.outlineDark
                                  : AppTheme.primary.withAlpha(102),
                            ),
                          ),
                          child: _isSaving
                              ? SizedBox(
                                  width: 14,
                                  height: 14,
                                  child: CircularProgressIndicator(
                                    strokeWidth: 2,
                                    color: AppTheme.primary,
                                  ),
                                )
                              : Text(
                                  'Save',
                                  style: theme.textTheme.labelMedium?.copyWith(
                                    color: AppTheme.primary,
                                    fontWeight: FontWeight.w700,
                                    fontSize: 13,
                                  ),
                                ),
                        ),
                      ),
                    ],
                  ),
                ),

                const SizedBox(height: 8),

                // Scrollable settings
                Expanded(
                  child: ListView(
                    padding: const EdgeInsets.fromLTRB(20, 16, 20, 24),
                    children: [
                      // Alert Threshold
                      SettingsSectionCardWidget(
                        title: 'Alert Threshold',
                        iconName: 'alarm',
                        child: ThresholdSliderWidget(
                          value: _alertThreshold,
                          onChanged: (v) => setState(() => _alertThreshold = v),
                        ),
                      ),
                      const SizedBox(height: 12),

                      // Alert Behavior
                      SettingsSectionCardWidget(
                        title: 'Alert Behavior',
                        iconName: 'notifications',
                        child: AlertBehaviorWidget(
                          vibrationEnabled: _vibrationEnabled,
                          dndOverride: _dndOverride,
                          selectedTone: _selectedTone,
                          alertTones: _alertTones,
                          onVibrationChanged: (v) =>
                              setState(() => _vibrationEnabled = v),
                          onDndOverrideChanged: (v) =>
                              setState(() => _dndOverride = v),
                          onToneChanged: (v) =>
                              setState(() => _selectedTone = v),
                        ),
                      ),
                      const SizedBox(height: 12),

                      // Temperature Alerts
                      SettingsSectionCardWidget(
                        title: 'Temperature Alerts',
                        iconName: 'device_thermostat',
                        child: TemperatureAlertWidget(
                          enabled: _tempAlertEnabled,
                          threshold: _tempAlertThreshold,
                          onEnabledChanged: (v) =>
                              setState(() => _tempAlertEnabled = v),
                          onThresholdChanged: (v) =>
                              setState(() => _tempAlertThreshold = v),
                        ),
                      ),
                      const SizedBox(height: 12),

                      // About
                      SettingsSectionCardWidget(
                        title: 'About',
                        iconName: 'info',
                        child: const AboutSectionWidget(),
                      ),
                      const SizedBox(height: 12),

                      // Device Compatibility note
                      Container(
                        padding: const EdgeInsets.all(14),
                        decoration: BoxDecoration(
                          color: AppTheme.surfaceDark,
                          borderRadius: BorderRadius.circular(12),
                          border: Border.all(
                            color: AppTheme.warning.withAlpha(80),
                            width: 1,
                          ),
                        ),
                        child: Row(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            CustomIconWidget(
                              iconName: 'info_outline',
                              color: AppTheme.warning,
                              size: 16,
                            ),
                            const SizedBox(width: 10),
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(
                                    'Battery Cycle Count',
                                    style: Theme.of(context)
                                        .textTheme
                                        .labelMedium
                                        ?.copyWith(
                                          color: AppTheme.warning,
                                          fontWeight: FontWeight.w700,
                                        ),
                                  ),
                                  const SizedBox(height: 4),
                                  Text(
                                    'Cycle count tracking is only available on Android 14 (API 34) and above. On older devices, this card is hidden from the dashboard.',
                                    style: Theme.of(context).textTheme.bodySmall
                                        ?.copyWith(
                                          color: AppTheme.textSecondary,
                                          fontSize: 11,
                                          height: 1.5,
                                        ),
                                  ),
                                ],
                              ),
                            ),
                          ],
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
