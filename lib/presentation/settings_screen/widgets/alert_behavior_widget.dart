
import '../../../core/app_export.dart';

class AlertBehaviorWidget extends StatelessWidget {
  final bool vibrationEnabled;
  final bool dndOverride;
  final String selectedTone;
  final List<String> alertTones;
  final ValueChanged<bool> onVibrationChanged;
  final ValueChanged<bool> onDndOverrideChanged;
  final ValueChanged<String> onToneChanged;

  const AlertBehaviorWidget({
    required this.vibrationEnabled,
    required this.dndOverride,
    required this.selectedTone,
    required this.alertTones,
    required this.onVibrationChanged,
    required this.onDndOverrideChanged,
    required this.onToneChanged,
    super.key,
  });

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);

    return Column(
      children: [
        // Alert Tone selector
        Row(
          children: [
            Container(
              width: 32,
              height: 32,
              decoration: BoxDecoration(
                color: AppTheme.surfaceVariantDark,
                borderRadius: BorderRadius.circular(8),
              ),
              child: CustomIconWidget(
                iconName: 'volume_up',
                color: AppTheme.textSecondary,
                size: 16,
              ),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'Alert Tone',
                    style: theme.textTheme.bodyMedium?.copyWith(
                      fontWeight: FontWeight.w500,
                    ),
                  ),
                  Text(
                    'Sound when threshold reached',
                    style: theme.textTheme.bodySmall?.copyWith(
                      color: AppTheme.textMuted,
                    ),
                  ),
                ],
              ),
            ),
            _ToneDropdown(
              selectedTone: selectedTone,
              tones: alertTones,
              onChanged: onToneChanged,
              theme: theme,
            ),
          ],
        ),
        const SizedBox(height: 4),
        Container(height: 1, color: AppTheme.outlineVariantDark),
        const SizedBox(height: 4),

        // Vibration toggle
        _ToggleRow(
          iconName: 'vibration',
          title: 'Vibration',
          subtitle: 'Vibrate with alert sound',
          value: vibrationEnabled,
          onChanged: onVibrationChanged,
          theme: theme,
        ),
        const SizedBox(height: 4),
        Container(height: 1, color: AppTheme.outlineVariantDark),
        const SizedBox(height: 4),

        // DND override toggle
        _ToggleRow(
          iconName: 'do_not_disturb_on',
          title: 'Override Do Not Disturb',
          subtitle: 'Alert sounds even in DND mode',
          value: dndOverride,
          onChanged: onDndOverrideChanged,
          theme: theme,
          accentColor: AppTheme.warning,
        ),
      ],
    );
  }
}

class _ToggleRow extends StatelessWidget {
  final String iconName;
  final String title;
  final String subtitle;
  final bool value;
  final ValueChanged<bool> onChanged;
  final ThemeData theme;
  final Color? accentColor;

  const _ToggleRow({
    required this.iconName,
    required this.title,
    required this.subtitle,
    required this.value,
    required this.onChanged,
    required this.theme,
    this.accentColor,
  });

  @override
  Widget build(BuildContext context) {
    return Row(
      children: [
        Container(
          width: 32,
          height: 32,
          decoration: BoxDecoration(
            color: AppTheme.surfaceVariantDark,
            borderRadius: BorderRadius.circular(8),
          ),
          child: CustomIconWidget(
            iconName: iconName,
            color: accentColor ?? AppTheme.textSecondary,
            size: 16,
          ),
        ),
        const SizedBox(width: 12),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                title,
                style: theme.textTheme.bodyMedium?.copyWith(
                  fontWeight: FontWeight.w500,
                ),
              ),
              Text(
                subtitle,
                style: theme.textTheme.bodySmall?.copyWith(
                  color: AppTheme.textMuted,
                ),
              ),
            ],
          ),
        ),
        Switch(value: value, onChanged: onChanged),
      ],
    );
  }
}

class _ToneDropdown extends StatelessWidget {
  final String selectedTone;
  final List<String> tones;
  final ValueChanged<String> onChanged;
  final ThemeData theme;

  const _ToneDropdown({
    required this.selectedTone,
    required this.tones,
    required this.onChanged,
    required this.theme,
  });

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: () async {
        final result = await showModalBottomSheet<String>(
          context: context,
          backgroundColor: AppTheme.surfaceDark,
          shape: const RoundedRectangleBorder(
            borderRadius: BorderRadius.vertical(top: Radius.circular(16)),
          ),
          builder: (ctx) =>
              _TonePickerSheet(tones: tones, selectedTone: selectedTone),
        );
        if (result != null) onChanged(result);
      },
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
        decoration: BoxDecoration(
          color: AppTheme.surfaceVariantDark,
          borderRadius: BorderRadius.circular(8),
          border: Border.all(color: AppTheme.outlineDark, width: 1),
        ),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            Text(
              selectedTone,
              style: theme.textTheme.bodySmall?.copyWith(
                color: AppTheme.textPrimary,
                fontWeight: FontWeight.w500,
              ),
            ),
            const SizedBox(width: 4),
            CustomIconWidget(
              iconName: 'chevron_right',
              color: AppTheme.textMuted,
              size: 14,
            ),
          ],
        ),
      ),
    );
  }
}

class _TonePickerSheet extends StatelessWidget {
  final List<String> tones;
  final String selectedTone;

  const _TonePickerSheet({required this.tones, required this.selectedTone});

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    return SafeArea(
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          Container(
            width: 36,
            height: 4,
            margin: const EdgeInsets.only(top: 12, bottom: 16),
            decoration: BoxDecoration(
              color: AppTheme.outlineDark,
              borderRadius: BorderRadius.circular(2),
            ),
          ),
          Padding(
            padding: const EdgeInsets.fromLTRB(20, 0, 20, 8),
            child: Text(
              'Select Alert Tone',
              style: theme.textTheme.titleSmall?.copyWith(
                fontWeight: FontWeight.w700,
              ),
            ),
          ),
          ...tones.map((tone) {
            final isSelected = tone == selectedTone;
            return InkWell(
              onTap: () => Navigator.of(context).pop(tone),
              child: Container(
                padding: const EdgeInsets.symmetric(
                  horizontal: 20,
                  vertical: 14,
                ),
                child: Row(
                  children: [
                    CustomIconWidget(
                      iconName: 'music_note',
                      color: isSelected ? AppTheme.primary : AppTheme.textMuted,
                      size: 16,
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: Text(
                        tone,
                        style: theme.textTheme.bodyMedium?.copyWith(
                          color: isSelected
                              ? AppTheme.primary
                              : AppTheme.textPrimary,
                          fontWeight: isSelected
                              ? FontWeight.w600
                              : FontWeight.w400,
                        ),
                      ),
                    ),
                    if (isSelected)
                      CustomIconWidget(
                        iconName: 'check_circle',
                        color: AppTheme.primary,
                        size: 18,
                      ),
                  ],
                ),
              ),
            );
          }),
          const SizedBox(height: 12),
        ],
      ),
    );
  }
}
