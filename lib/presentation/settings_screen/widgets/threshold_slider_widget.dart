import 'package:flutter/services.dart';

import '../../../core/app_export.dart';

class ThresholdSliderWidget extends StatelessWidget {
  final int value;
  final ValueChanged<int> onChanged;

  const ThresholdSliderWidget({
    required this.value,
    required this.onChanged,
    super.key,
  });

  Color _thresholdColor(int v) {
    if (v >= 90) return AppTheme.alertRed;
    if (v >= 80) return AppTheme.primary;
    return AppTheme.warning;
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final color = _thresholdColor(value);

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'Alert when battery reaches',
                  style: theme.textTheme.bodySmall?.copyWith(
                    color: AppTheme.textSecondary,
                  ),
                ),
                const SizedBox(height: 4),
                Row(
                  crossAxisAlignment: CrossAxisAlignment.baseline,
                  textBaseline: TextBaseline.alphabetic,
                  children: [
                    Text(
                      '$value',
                      style: TextStyle(
                        fontSize: 36,
                        fontWeight: FontWeight.w800,
                        color: color,
                        fontFeatures: const [FontFeature.tabularFigures()],
                        height: 1.0,
                      ),
                    ),
                    Text(
                      '%',
                      style: TextStyle(
                        fontSize: 18,
                        fontWeight: FontWeight.w600,
                        color: color.withAlpha(179),
                      ),
                    ),
                  ],
                ),
              ],
            ),
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
              decoration: BoxDecoration(
                color: color.withAlpha(31),
                borderRadius: BorderRadius.circular(8),
                border: Border.all(color: color.withAlpha(77), width: 1),
              ),
              child: Column(
                children: [
                  Text(
                    value >= 90
                        ? 'High risk'
                        : value >= 80
                        ? 'Recommended'
                        : 'Conservative',
                    style: TextStyle(
                      fontSize: 11,
                      fontWeight: FontWeight.w600,
                      color: color,
                      letterSpacing: 0.3,
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
        const SizedBox(height: 12),
        SliderTheme(
          data: SliderTheme.of(context).copyWith(
            activeTrackColor: color,
            thumbColor: color,
            overlayColor: color.withAlpha(31),
            inactiveTrackColor: AppTheme.outlineDark,
            trackHeight: 3,
          ),
          child: Slider(
            value: value.toDouble(),
            min: 60,
            max: 100,
            divisions: 40,
            onChanged: (v) {
              HapticFeedback.selectionClick();
              onChanged(v.round());
            },
          ),
        ),
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Text(
              '60%',
              style: theme.textTheme.labelSmall?.copyWith(
                color: AppTheme.textMuted,
              ),
            ),
            Text(
              '80% (default)',
              style: theme.textTheme.labelSmall?.copyWith(
                color: AppTheme.textMuted,
              ),
            ),
            Text(
              '100%',
              style: theme.textTheme.labelSmall?.copyWith(
                color: AppTheme.textMuted,
              ),
            ),
          ],
        ),
      ],
    );
  }
}
