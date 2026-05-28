
import '../../../core/app_export.dart';

class ChargingStatsRowWidget extends StatelessWidget {
  final double temperature;
  final double chargingSpeedW;
  final int voltage;
  final bool isCharging;

  const ChargingStatsRowWidget({
    required this.temperature,
    required this.chargingSpeedW,
    required this.voltage,
    required this.isCharging,
    super.key,
  });

  Color _tempColor() {
    if (temperature >= 45) return AppTheme.alertRed;
    if (temperature >= 40) return AppTheme.warning;
    return AppTheme.primary;
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);

    return Row(
      children: [
        Expanded(
          child: _StatCard(
            iconName: 'device_thermostat',
            label: 'Temp',
            value: '${temperature.toStringAsFixed(1)}°C',
            valueColor: _tempColor(),
            theme: theme,
          ),
        ),
        const SizedBox(width: 12),
        Expanded(
          child: _StatCard(
            iconName: 'electric_bolt',
            label: 'Speed',
            value: isCharging ? '${chargingSpeedW.toStringAsFixed(1)}W' : '—',
            valueColor: isCharging ? AppTheme.primary : AppTheme.textMuted,
            theme: theme,
          ),
        ),
        const SizedBox(width: 12),
        Expanded(
          child: _StatCard(
            iconName: 'cable',
            label: 'Voltage',
            value: '${(voltage / 1000).toStringAsFixed(2)}V',
            valueColor: AppTheme.textPrimary,
            theme: theme,
          ),
        ),
      ],
    );
  }
}

class _StatCard extends StatelessWidget {
  final String iconName;
  final String label;
  final String value;
  final Color valueColor;
  final ThemeData theme;

  const _StatCard({
    required this.iconName,
    required this.label,
    required this.value,
    required this.valueColor,
    required this.theme,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 14),
      decoration: BoxDecoration(
        color: AppTheme.surfaceDark,
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: AppTheme.outlineDark, width: 1),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              CustomIconWidget(
                iconName: iconName,
                color: AppTheme.textMuted,
                size: 14,
              ),
              const SizedBox(width: 4),
              Text(
                label,
                style: theme.textTheme.labelSmall?.copyWith(
                  color: AppTheme.textMuted,
                  fontSize: 10,
                  letterSpacing: 0.5,
                ),
              ),
            ],
          ),
          const SizedBox(height: 6),
          Text(
            value,
            style: TextStyle(
              fontSize: 18,
              fontWeight: FontWeight.w700,
              color: valueColor,
              fontFeatures: const [FontFeature.tabularFigures()],
            ),
          ),
        ],
      ),
    );
  }
}
