
import '../../../core/app_export.dart';

class MonitoringToggleWidget extends StatelessWidget {
  final bool isMonitoring;
  final bool isCharging;
  final VoidCallback onToggle;

  const MonitoringToggleWidget({
    required this.isMonitoring,
    required this.isCharging,
    required this.onToggle,
    super.key,
  });

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);

    return Column(
      children: [
        GestureDetector(
          onTap: onToggle,
          child: AnimatedContainer(
            duration: const Duration(milliseconds: 200),
            curve: Curves.easeOutCubic,
            width: double.infinity,
            padding: const EdgeInsets.symmetric(vertical: 16),
            decoration: BoxDecoration(
              color: isMonitoring
                  ? AppTheme.primaryContainer
                  : AppTheme.surfaceVariantDark,
              borderRadius: BorderRadius.circular(12),
              border: Border.all(
                color: isMonitoring
                    ? AppTheme.primary.withAlpha(102)
                    : AppTheme.outlineDark,
                width: 1,
              ),
            ),
            child: Row(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                CustomIconWidget(
                  iconName: isMonitoring ? 'pause_circle' : 'play_circle',
                  color: isMonitoring
                      ? AppTheme.primary
                      : AppTheme.textSecondary,
                  size: 20,
                ),
                const SizedBox(width: 8),
                Text(
                  isMonitoring ? 'Monitoring Active' : 'Start Monitoring',
                  style: theme.textTheme.labelLarge?.copyWith(
                    color: isMonitoring
                        ? AppTheme.primary
                        : AppTheme.textSecondary,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ],
            ),
          ),
        ),
        if (!isCharging) ...[
          const SizedBox(height: 10),
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
            decoration: BoxDecoration(
              color: AppTheme.warningContainer,
              borderRadius: BorderRadius.circular(8),
              border: Border.all(
                color: AppTheme.warning.withAlpha(77),
                width: 1,
              ),
            ),
            child: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                CustomIconWidget(
                  iconName: 'warning_amber',
                  color: AppTheme.warning,
                  size: 14,
                ),
                const SizedBox(width: 6),
                Text(
                  'Charger not connected',
                  style: theme.textTheme.bodySmall?.copyWith(
                    color: AppTheme.warning,
                    fontSize: 12,
                  ),
                ),
              ],
            ),
          ),
        ],
      ],
    );
  }
}
