
import '../core/app_export.dart';

// V5 Dot Minimal — small dot below active icon, label animates in/out with AnimatedSize
class AppNavigation extends StatefulWidget {
  final StatefulNavigationShell navigationShell;

  const AppNavigation({required this.navigationShell, super.key});

  @override
  State<AppNavigation> createState() => _AppNavigationState();
}

class _AppNavigationState extends State<AppNavigation> {
  int get _selectedVisualIndex => widget.navigationShell.currentIndex;

  static const List<_TabSpec> _tabs = [
    _TabSpec(
      icon: 'battery_charging_full',
      selectedIcon: 'battery_charging_full',
      label: 'Monitor',
      branchIndex: 0,
    ),
    _TabSpec(
      icon: 'settings',
      selectedIcon: 'settings',
      label: 'Settings',
      branchIndex: 1,
    ),
  ];

  void _onTabTap(int visualIndex) {
    final tab = _tabs[visualIndex];
    if (tab.branchIndex == null) return; // stub tab — silent ignore
    widget.navigationShell.goBranch(
      tab.branchIndex!,
      initialLocation: tab.branchIndex == widget.navigationShell.currentIndex,
    );
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    return Container(
      decoration: BoxDecoration(
        color: const Color(0xFF111111),
        border: Border(
          top: BorderSide(color: const Color(0xFF2A2A2A), width: 1),
        ),
      ),
      child: SafeArea(
        top: false,
        child: SizedBox(
          height: 60,
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceAround,
            children: List.generate(_tabs.length, (i) {
              final tab = _tabs[i];
              final isActive = i == _selectedVisualIndex;
              final isStub = tab.branchIndex == null;

              return GestureDetector(
                onTap: () => _onTabTap(i),
                behavior: HitTestBehavior.opaque,
                child: Opacity(
                  opacity: isStub ? 0.4 : 1.0,
                  child: SizedBox(
                    width: 80,
                    child: Column(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: [
                        CustomIconWidget(
                          iconName: isActive ? tab.selectedIcon : tab.icon,
                          color: isActive
                              ? const Color(0xFF00E5A0)
                              : const Color(0xFF888888),
                          size: 22,
                        ),
                        AnimatedSize(
                          duration: const Duration(milliseconds: 200),
                          curve: Curves.easeOutCubic,
                          child: isActive
                              ? Padding(
                                  padding: const EdgeInsets.only(top: 3),
                                  child: Text(
                                    tab.label,
                                    style: theme.textTheme.labelSmall?.copyWith(
                                      color: const Color(0xFF00E5A0),
                                      fontSize: 10,
                                      fontWeight: FontWeight.w600,
                                    ),
                                  ),
                                )
                              : const SizedBox.shrink(),
                        ),
                        AnimatedContainer(
                          duration: const Duration(milliseconds: 200),
                          curve: Curves.easeOutCubic,
                          width: isActive ? 4 : 0,
                          height: isActive ? 4 : 0,
                          margin: const EdgeInsets.only(top: 2),
                          decoration: BoxDecoration(
                            color: isActive
                                ? const Color(0xFF00E5A0)
                                : Colors.transparent,
                            shape: BoxShape.circle,
                          ),
                        ),
                      ],
                    ),
                  ),
                ),
              );
            }),
          ),
        ),
      ),
    );
  }
}

class _TabSpec {
  final String icon;
  final String selectedIcon;
  final String label;
  final int? branchIndex; // null = stub tab

  const _TabSpec({
    required this.icon,
    required this.selectedIcon,
    required this.label,
    required this.branchIndex,
  });
}
