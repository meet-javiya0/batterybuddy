
import '../../../core/app_export.dart';

class SettingsSectionCardWidget extends StatelessWidget {
  final String title;
  final String iconName;
  final Widget child;

  const SettingsSectionCardWidget({
    required this.title,
    required this.iconName,
    required this.child,
    super.key,
  });

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    return Container(
      decoration: BoxDecoration(
        color: AppTheme.surfaceDark,
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: AppTheme.outlineDark, width: 1),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 14, 16, 0),
            child: Row(
              children: [
                CustomIconWidget(
                  iconName: iconName,
                  color: AppTheme.textMuted,
                  size: 14,
                ),
                const SizedBox(width: 6),
                Text(
                  title.toUpperCase(),
                  style: theme.textTheme.labelSmall?.copyWith(
                    color: AppTheme.textMuted,
                    fontSize: 10,
                    letterSpacing: 1.2,
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 4),
          Container(
            width: double.infinity,
            height: 1,
            color: AppTheme.outlineDark,
            margin: const EdgeInsets.only(top: 10),
          ),
          Padding(padding: const EdgeInsets.all(16), child: child),
        ],
      ),
    );
  }
}
