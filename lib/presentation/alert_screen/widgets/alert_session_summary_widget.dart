
import '../../../core/app_export.dart';

class AlertSessionSummaryWidget extends StatelessWidget {
  final int startPercent;
  final int thresholdReached;
  final int sessionDurationSeconds;
  final double avgTemperature;

  const AlertSessionSummaryWidget({
    required this.startPercent,
    required this.thresholdReached,
    required this.sessionDurationSeconds,
    required this.avgTemperature,
    super.key,
  });

  String _formatDuration(int seconds) {
    final h = seconds ~/ 3600;
    final m = (seconds % 3600) ~/ 60;
    final s = seconds % 60;
    if (h > 0) return '${h}h ${m.toString().padLeft(2, '0')}m';
    if (m > 0) return '${m}m ${s.toString().padLeft(2, '0')}s';
    return '${s}s';
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final gained = thresholdReached - startPercent;

    final summaryItems = [
      _SummaryItem(
        label: 'Started at',
        value: '$startPercent%',
        iconName: 'battery_3_bar',
        color: AppTheme.textSecondary,
      ),
      _SummaryItem(
        label: 'Charged',
        value: '+$gained%',
        iconName: 'electric_bolt',
        color: AppTheme.primary,
      ),
      _SummaryItem(
        label: 'Duration',
        value: _formatDuration(sessionDurationSeconds),
        iconName: 'timer',
        color: AppTheme.textSecondary,
      ),
      _SummaryItem(
        label: 'Avg temp',
        value: '${avgTemperature.toStringAsFixed(1)}°C',
        iconName: 'device_thermostat',
        color: avgTemperature >= 40 ? AppTheme.warning : AppTheme.textSecondary,
      ),
    ];

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          'Session Summary',
          style: theme.textTheme.labelMedium?.copyWith(
            color: AppTheme.textMuted,
            letterSpacing: 1,
            fontSize: 11,
          ),
        ),
        const SizedBox(height: 10),
        Row(
          children: List.generate(summaryItems.length, (i) {
            final item = summaryItems[i];
            return Expanded(
              child: Container(
                margin: EdgeInsets.only(
                  right: i < summaryItems.length - 1 ? 8 : 0,
                ),
                padding: const EdgeInsets.symmetric(
                  horizontal: 10,
                  vertical: 12,
                ),
                decoration: BoxDecoration(
                  color: AppTheme.surfaceDark,
                  borderRadius: BorderRadius.circular(10),
                  border: Border.all(color: AppTheme.outlineDark, width: 1),
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    CustomIconWidget(
                      iconName: item.iconName,
                      color: item.color,
                      size: 14,
                    ),
                    const SizedBox(height: 6),
                    Text(
                      item.value,
                      style: TextStyle(
                        fontSize: 14,
                        fontWeight: FontWeight.w700,
                        color: item.color,
                        fontFeatures: const [FontFeature.tabularFigures()],
                      ),
                    ),
                    const SizedBox(height: 2),
                    Text(
                      item.label,
                      style: theme.textTheme.labelSmall?.copyWith(
                        fontSize: 9,
                        color: AppTheme.textMuted,
                      ),
                    ),
                  ],
                ),
              ),
            );
          }),
        ),
      ],
    );
  }
}

class _SummaryItem {
  final String label;
  final String value;
  final String iconName;
  final Color color;

  const _SummaryItem({
    required this.label,
    required this.value,
    required this.iconName,
    required this.color,
  });
}
