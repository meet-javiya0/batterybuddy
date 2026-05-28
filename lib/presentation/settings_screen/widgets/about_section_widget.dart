
import '../../../core/app_export.dart';

class AboutSectionWidget extends StatelessWidget {
  const AboutSectionWidget({super.key});

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);

    final items = [
      _AboutItem(iconName: 'phone_android', label: 'Version', value: '1.0.0'),
      _AboutItem(
        iconName: 'shield',
        label: 'Privacy',
        value: 'No data collected',
      ),
      _AboutItem(
        iconName: 'power_off',
        label: 'Network',
        value: 'Fully offline',
      ),
      _AboutItem(iconName: 'memory', label: 'Storage', value: 'Local only'),
    ];

    return Column(
      children: [
        // App identity row
        Row(
          children: [
            Container(
              width: 44,
              height: 44,
              decoration: BoxDecoration(
                color: AppTheme.primaryContainer,
                borderRadius: BorderRadius.circular(10),
              ),
              child: CustomIconWidget(
                iconName: 'battery_charging_full',
                color: AppTheme.primary,
                size: 22,
              ),
            ),
            const SizedBox(width: 12),
            Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'BatteryBuddy',
                  style: theme.textTheme.titleSmall?.copyWith(
                    fontWeight: FontWeight.w700,
                    color: AppTheme.primary,
                  ),
                ),
                Text(
                  'Battery health monitor',
                  style: theme.textTheme.bodySmall?.copyWith(
                    color: AppTheme.textMuted,
                  ),
                ),
              ],
            ),
          ],
        ),
        const SizedBox(height: 16),
        Container(height: 1, color: AppTheme.outlineVariantDark),
        const SizedBox(height: 12),
        ...items.map((item) {
          return Padding(
            padding: const EdgeInsets.only(bottom: 10),
            child: Row(
              children: [
                CustomIconWidget(
                  iconName: item.iconName,
                  color: AppTheme.textMuted,
                  size: 14,
                ),
                const SizedBox(width: 10),
                Text(
                  item.label,
                  style: theme.textTheme.bodySmall?.copyWith(
                    color: AppTheme.textSecondary,
                  ),
                ),
                const Spacer(),
                Text(
                  item.value,
                  style: theme.textTheme.bodySmall?.copyWith(
                    color: AppTheme.textPrimary,
                    fontWeight: FontWeight.w500,
                  ),
                ),
              ],
            ),
          );
        }),
      ],
    );
  }
}

class _AboutItem {
  final String iconName;
  final String label;
  final String value;

  const _AboutItem({
    required this.iconName,
    required this.label,
    required this.value,
  });
}
