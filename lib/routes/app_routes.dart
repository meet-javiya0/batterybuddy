import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import '../widgets/app_scaffold.dart';
import '../presentation/home_dashboard_screen/home_dashboard_screen.dart';
import '../presentation/alert_screen/alert_screen.dart';
import '../presentation/settings_screen/settings_screen.dart';

class AppRoutes {
  static const String initial = '/';
  static const String homeDashboardScreen = '/home-dashboard-screen';
  static const String alertScreen = '/alert-screen';
  static const String settingsScreen = '/settings-screen';
}

final GoRouter appRouter = GoRouter(
  initialLocation: AppRoutes.initial,
  routes: [
    GoRoute(
      path: AppRoutes.initial,
      pageBuilder: (context, state) => CustomTransitionPage(
        key: state.pageKey,
        child: const HomeDashboardScreen(),
        transitionDuration: const Duration(milliseconds: 280),
        transitionsBuilder: (context, animation, secondaryAnimation, child) {
          return FadeTransition(
            opacity: CurvedAnimation(
              parent: animation,
              curve: Curves.easeOutCubic,
            ),
            child: child,
          );
        },
      ),
    ),
    StatefulShellRoute.indexedStack(
      builder: (context, state, navigationShell) {
        return AppScaffold(navigationShell: navigationShell);
      },
      branches: [
        StatefulShellBranch(
          routes: [
            GoRoute(
              path: AppRoutes.homeDashboardScreen,
              builder: (context, state) => const HomeDashboardScreen(),
            ),
          ],
        ),
        StatefulShellBranch(
          routes: [
            GoRoute(
              path: AppRoutes.settingsScreen,
              builder: (context, state) => const SettingsScreen(),
            ),
          ],
        ),
      ],
    ),
    GoRoute(
      path: AppRoutes.alertScreen,
      builder: (context, state) {
        final extra = state.extra as Map<String, dynamic>?;
        return AlertScreen(
          thresholdReached: extra?['thresholdReached'] as int? ?? 80,
          sessionDurationSeconds: extra?['sessionDurationSeconds'] as int? ?? 0,
          startPercent: extra?['startPercent'] as int? ?? 0,
          avgTemperature: extra?['avgTemperature'] as double? ?? 0.0,
        );
      },
    ),
  ],
);
