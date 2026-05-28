import '../../../core/app_export.dart';

class QuickStatCardsWidget extends StatelessWidget {
  final String batteryHealth;
  final int cycleCount;
  final int voltage;
  final int alertThreshold;
  final int androidSdkVersion;

  const QuickStatCardsWidget({
    required this.batteryHealth,
    required this.cycleCount,
    required this.voltage,
    required this.alertThreshold,
    required this.androidSdkVersion,
    super.key,
  });

  Color _healthColor(String health) {
    switch (health.toLowerCase()) {
      case 'good':
      case 'excellent':
        return AppTheme.primary;
      case 'fair':
        return AppTheme.warning;
      case 'poor':
        return AppTheme.alertRed;
      default:
        return AppTheme.textSecondary;
    }
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);

    // Android 14 = API 34 (UPSIDE_DOWN_CAKE)
    final showCycles = androidSdkVersion == 0 || androidSdkVersion >= 34;

    final cards = [
      _QuickStatData(
        iconName: 'health_and_safety',
        label: 'Health',
        value: batteryHealth,
        valueColor: _healthColor(batteryHealth),
        sublabel: 'Battery condition',
      ),
      if (showCycles)
        _QuickStatData(
          iconName: 'loop',
          label: 'Cycles',
          value: cycleCount >= 0 ? '$cycleCount' : 'N/A',
          valueColor: cycleCount > 500
              ? AppTheme.warning
              : AppTheme.textPrimary,
          sublabel: cycleCount >= 0 ? 'Charge cycles' : 'Android 14+ only',
        ),
      _QuickStatData(
        iconName: 'alarm',
        label: 'Alert At',
        value: '$alertThreshold%',
        valueColor: AppTheme.alertRed,
        sublabel: 'Threshold set',
      ),
    ];

    return SizedBox(
      height: 104,
      child: ListView.separated(
        scrollDirection: Axis.horizontal,
        padding: const EdgeInsets.symmetric(horizontal: 20),
        itemCount: cards.length,
        separatorBuilder: (_, __) => const SizedBox(width: 10),
        itemBuilder: (context, i) {
          final card = cards[i];
          return Container(
            width: 130,
            padding: const EdgeInsets.all(14),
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
                      iconName: card.iconName,
                      color: AppTheme.textMuted,
                      size: 13,
                    ),
                    const SizedBox(width: 4),
                    Text(
                      card.label,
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
                  card.value,
                  style: TextStyle(
                    fontSize: 18,
                    fontWeight: FontWeight.w700,
                    color: card.valueColor,
                    fontFeatures: const [FontFeature.tabularFigures()],
                  ),
                ),
                const SizedBox(height: 2),
                Text(
                  card.sublabel,
                  style: theme.textTheme.labelSmall?.copyWith(
                    fontSize: 9,
                    color: AppTheme.textMuted,
                  ),
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                ),
              ],
            ),
          );
        },
      ),
    );
  }
}

class _QuickStatData {
  final String iconName;
  final String label;
  final String value;
  final Color valueColor;
  final String sublabel;

  const _QuickStatData({
    required this.iconName,
    required this.label,
    required this.value,
    required this.valueColor,
    required this.sublabel,
  });
}
