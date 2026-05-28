import 'dart:math' as math;

import '../../../core/app_export.dart';

class BatteryArcWidget extends StatelessWidget {
  final int batteryPercent;
  final bool isCharging;
  final int alertThreshold;
  final Animation<double>? pulseAnimation;

  const BatteryArcWidget({
    required this.batteryPercent,
    required this.isCharging,
    required this.alertThreshold,
    this.pulseAnimation,
    super.key,
  });

  Color _arcColor() {
    if (batteryPercent >= alertThreshold) return AppTheme.alertRed;
    if (batteryPercent >= alertThreshold - 10) return AppTheme.warning;
    return AppTheme.primary;
  }

  @override
  Widget build(BuildContext context) {
    final arcColor = _arcColor();

    return Column(
      children: [
        SizedBox(
          width: 240,
          height: 240,
          child: Stack(
            alignment: Alignment.center,
            children: [
              // Background arc track
              CustomPaint(
                size: const Size(240, 240),
                painter: _ArcPainter(
                  progress: 1.0,
                  color: AppTheme.outlineDark,
                  strokeWidth: 12,
                  startAngle: 150,
                  sweepAngle: 240,
                ),
              ),
              // Progress arc
              CustomPaint(
                size: const Size(240, 240),
                painter: _ArcPainter(
                  progress: batteryPercent / 100.0,
                  color: arcColor,
                  strokeWidth: 12,
                  startAngle: 150,
                  sweepAngle: 240,
                  glowColor: arcColor,
                ),
              ),
              // Threshold marker
              CustomPaint(
                size: const Size(240, 240),
                painter: _ThresholdMarkerPainter(
                  thresholdPercent: alertThreshold / 100.0,
                  startAngle: 150,
                  sweepAngle: 240,
                  color: AppTheme.alertRed.withAlpha(153),
                ),
              ),
              // Center content
              Column(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  if (isCharging)
                    CustomIconWidget(
                      iconName: 'electric_bolt',
                      color: arcColor,
                      size: 20,
                    ),
                  Text(
                    '$batteryPercent%',
                    style: TextStyle(
                      fontSize: 52,
                      fontWeight: FontWeight.w700,
                      color: arcColor,
                      fontFeatures: const [FontFeature.tabularFigures()],
                      height: 1.0,
                    ),
                  ),
                  const SizedBox(height: 4),
                  Text(
                    isCharging ? 'Charging' : 'Not charging',
                    style: TextStyle(
                      fontSize: 12,
                      color: AppTheme.textSecondary,
                      fontWeight: FontWeight.w500,
                      letterSpacing: 0.5,
                    ),
                  ),
                  const SizedBox(height: 4),
                  Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 8,
                      vertical: 2,
                    ),
                    decoration: BoxDecoration(
                      color: arcColor.withAlpha(31),
                      borderRadius: BorderRadius.circular(4),
                    ),
                    child: Text(
                      'Alert at $alertThreshold%',
                      style: TextStyle(
                        fontSize: 10,
                        color: arcColor.withAlpha(204),
                        fontWeight: FontWeight.w600,
                        letterSpacing: 0.3,
                      ),
                    ),
                  ),
                ],
              ),
            ],
          ),
        ),
      ],
    );
  }
}

class _ArcPainter extends CustomPainter {
  final double progress;
  final Color color;
  final double strokeWidth;
  final double startAngle;
  final double sweepAngle;
  final Color? glowColor;

  _ArcPainter({
    required this.progress,
    required this.color,
    required this.strokeWidth,
    required this.startAngle,
    required this.sweepAngle,
    this.glowColor,
  });

  @override
  void paint(Canvas canvas, Size size) {
    final rect = Rect.fromCircle(
      center: Offset(size.width / 2, size.height / 2),
      radius: (size.width / 2) - strokeWidth / 2,
    );

    if (glowColor != null && progress > 0.02) {
      final glowPaint = Paint()
        ..color = glowColor!.withAlpha(64)
        ..strokeWidth = strokeWidth + 6
        ..style = PaintingStyle.stroke
        ..strokeCap = StrokeCap.round
        ..maskFilter = const MaskFilter.blur(BlurStyle.normal, 4);
      canvas.drawArc(
        rect,
        _toRad(startAngle),
        _toRad(sweepAngle * progress),
        false,
        glowPaint,
      );
    }

    final paint = Paint()
      ..color = color
      ..strokeWidth = strokeWidth
      ..style = PaintingStyle.stroke
      ..strokeCap = StrokeCap.round;

    canvas.drawArc(
      rect,
      _toRad(startAngle),
      _toRad(sweepAngle * progress),
      false,
      paint,
    );
  }

  double _toRad(double deg) => deg * math.pi / 180;

  @override
  bool shouldRepaint(_ArcPainter old) =>
      old.progress != progress || old.color != color;
}

class _ThresholdMarkerPainter extends CustomPainter {
  final double thresholdPercent;
  final double startAngle;
  final double sweepAngle;
  final Color color;

  _ThresholdMarkerPainter({
    required this.thresholdPercent,
    required this.startAngle,
    required this.sweepAngle,
    required this.color,
  });

  @override
  void paint(Canvas canvas, Size size) {
    final center = Offset(size.width / 2, size.height / 2);
    final radius = (size.width / 2) - 6;
    final angle = (startAngle + sweepAngle * thresholdPercent) * math.pi / 180;
    final dx = center.dx + radius * math.cos(angle);
    final dy = center.dy + radius * math.sin(angle);

    final paint = Paint()
      ..color = color
      ..strokeWidth = 2.5
      ..style = PaintingStyle.stroke
      ..strokeCap = StrokeCap.round;

    // Small dash at threshold
    final innerDx = center.dx + (radius - 10) * math.cos(angle);
    final innerDy = center.dy + (radius - 10) * math.sin(angle);
    canvas.drawLine(Offset(innerDx, innerDy), Offset(dx, dy), paint);
  }

  @override
  bool shouldRepaint(_ThresholdMarkerPainter old) =>
      old.thresholdPercent != thresholdPercent;
}
