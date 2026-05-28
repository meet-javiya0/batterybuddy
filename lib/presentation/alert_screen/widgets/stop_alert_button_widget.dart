
import '../../../core/app_export.dart';

class StopAlertButtonWidget extends StatelessWidget {
  final bool alertStopped;
  final VoidCallback onStop;
  final VoidCallback onDismiss;

  const StopAlertButtonWidget({
    required this.alertStopped,
    required this.onStop,
    required this.onDismiss,
    super.key,
  });

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);

    return AnimatedSwitcher(
      duration: const Duration(milliseconds: 300),
      child: alertStopped
          ? Column(
              key: const ValueKey('dismissed'),
              children: [
                SizedBox(
                  width: double.infinity,
                  child: FilledButton.icon(
                    onPressed: onDismiss,
                    style: FilledButton.styleFrom(
                      backgroundColor: AppTheme.primary,
                      foregroundColor: const Color(0xFF003D2A),
                      padding: const EdgeInsets.symmetric(vertical: 16),
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(12),
                      ),
                    ),
                    icon: CustomIconWidget(
                      iconName: 'arrow_back',
                      color: const Color(0xFF003D2A),
                      size: 18,
                    ),
                    label: Text(
                      'Back to Monitor',
                      style: theme.textTheme.labelLarge?.copyWith(
                        color: const Color(0xFF003D2A),
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                  ),
                ),
              ],
            )
          : SizedBox(
              key: const ValueKey('stop'),
              width: double.infinity,
              child: GestureDetector(
                onTap: onStop,
                child: Container(
                  padding: const EdgeInsets.symmetric(vertical: 18),
                  decoration: BoxDecoration(
                    color: AppTheme.alertRed,
                    borderRadius: BorderRadius.circular(12),
                    boxShadow: [
                      BoxShadow(
                        color: AppTheme.alertRed.withAlpha(89),
                        blurRadius: 16,
                        offset: const Offset(0, 4),
                      ),
                    ],
                  ),
                  child: Row(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      CustomIconWidget(
                        iconName: 'stop_circle',
                        color: Colors.white,
                        size: 22,
                      ),
                      const SizedBox(width: 10),
                      Text(
                        'Stop Alert',
                        style: theme.textTheme.titleMedium?.copyWith(
                          color: Colors.white,
                          fontWeight: FontWeight.w700,
                          fontSize: 17,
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
