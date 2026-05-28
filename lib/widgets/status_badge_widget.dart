import 'package:flutter/material.dart';

enum BatteryStatus { charging, discharging, full, unknown }

class StatusBadgeWidget extends StatelessWidget {
  final BatteryStatus status;
  final String? customLabel;

  const StatusBadgeWidget({required this.status, this.customLabel, super.key});

  Color _bgColor() {
    switch (status) {
      case BatteryStatus.charging:
        return const Color(0xFF003D2A);
      case BatteryStatus.full:
        return const Color(0xFF003D2A);
      case BatteryStatus.discharging:
        return const Color(0xFF2A2A2A);
      case BatteryStatus.unknown:
        return const Color(0xFF1A1A1A);
    }
  }

  Color _textColor() {
    switch (status) {
      case BatteryStatus.charging:
      case BatteryStatus.full:
        return const Color(0xFF00E5A0);
      case BatteryStatus.discharging:
        return const Color(0xFF888888);
      case BatteryStatus.unknown:
        return const Color(0xFF555555);
    }
  }

  String _label() {
    if (customLabel != null) return customLabel!;
    switch (status) {
      case BatteryStatus.charging:
        return 'CHARGING';
      case BatteryStatus.full:
        return 'FULL';
      case BatteryStatus.discharging:
        return 'NOT CHARGING';
      case BatteryStatus.unknown:
        return 'UNKNOWN';
    }
  }

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
      decoration: BoxDecoration(
        color: _bgColor(),
        borderRadius: BorderRadius.circular(4),
        border: Border.all(color: _textColor().withAlpha(77), width: 1),
      ),
      child: Text(
        _label(),
        style: TextStyle(
          fontSize: 10,
          fontWeight: FontWeight.w600,
          color: _textColor(),
          letterSpacing: 0.8,
        ),
      ),
    );
  }
}
