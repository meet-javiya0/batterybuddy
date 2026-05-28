import '../../../core/app_export.dart';

class AlertHeroWidget extends StatelessWidget {
  final int thresholdReached;
  final int alertElapsedSeconds;
  final bool alertStopped;
  final Animation<double>? pulseScale;

  const AlertHeroWidget({
    required this.thresholdReached,
    required this.alertElapsedSeconds,
    required this.alertStopped,
    this.pulseScale,
    super.key,
  });

  String _formatElapsed(int s) {
    final m = s ~/ 60;
    final sec = s % 60;
    return '${m.toString().padLeft(2, '0')}:${sec.toString().padLeft(2, '0')}';
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final color = alertStopped ? AppTheme.primary : AppTheme.alertRed;

    return Column(
      children: [
        // Icon (no pulse animation)
        Container(
          width: 100,
          height: 100,
          decoration: BoxDecoration(
            shape: BoxShape.circle,
            color: color.withAlpha(31),
            border: Border.all(color: color.withAlpha(102), width: 2),
            boxShadow: alertStopped
                ? []
                : [
                    BoxShadow(
                      color: color.withAlpha(77),
                      blurRadius: 24,
                      spreadRadius: 4,
                    ),
                  ],
          ),
          child: CustomIconWidget(
            iconName: alertStopped ? 'check_circle' : 'notifications_active',
            color: color,
            size: 44,
          ),
        ),
        const SizedBox(height: 24),

        // Main message
        Text(
          alertStopped ? 'Alert Stopped' : 'Threshold Reached!',
          style: theme.textTheme.headlineSmall?.copyWith(
            color: color,
            fontWeight: FontWeight.w700,
          ),
        ),
        const SizedBox(height: 8),

        // Large percentage display (static, no tween animation)
        Text(
          '$thresholdReached%',
          style: TextStyle(
            fontSize: 72,
            fontWeight: FontWeight.w800,
            color: color,
            height: 1.0,
            fontFeatures: const [FontFeature.tabularFigures()],
          ),
        ),
        const SizedBox(height: 4),
        Text(
          'Battery level',
          style: theme.textTheme.bodySmall?.copyWith(
            color: AppTheme.textMuted,
            letterSpacing: 0.5,
          ),
        ),
        const SizedBox(height: 16),

        // Alert timer
        if (!alertStopped)
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
            decoration: BoxDecoration(
              color: AppTheme.alertRedContainer,
              borderRadius: BorderRadius.circular(8),
              border: Border.all(
                color: AppTheme.alertRed.withAlpha(77),
                width: 1,
              ),
            ),
            child: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                CustomIconWidget(
                  iconName: 'timer',
                  color: AppTheme.alertRed,
                  size: 14,
                ),
                const SizedBox(width: 6),
                Text(
                  'Alert: ${_formatElapsed(alertElapsedSeconds)} / 00:30',
                  style: TextStyle(
                    fontSize: 13,
                    fontWeight: FontWeight.w600,
                    color: AppTheme.alertRed,
                    fontFeatures: const [FontFeature.tabularFigures()],
                  ),
                ),
              ],
            ),
          ),
      ],
    );
  }
}
