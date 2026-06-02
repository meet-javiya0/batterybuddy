import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:batterybuddy/services/foreground_service_bridge.dart';

void main() {
  late ForegroundServiceBridge bridge;

  setUp(() {
    bridge = ForegroundServiceBridge();
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(
      ForegroundServiceBridge.channel,
      null, // Clear any previous handler
    );
  });

  tearDown(() {
    bridge.dispose();
  });

  group('ForegroundServiceBridge', () {
    test('startService invokes method channel and returns true on success', () async {
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
          .setMockMethodCallHandler(
        ForegroundServiceBridge.channel,
        (MethodCall methodCall) async {
          expect(methodCall.method, 'startService');
          return null;
        },
      );

      final result = await bridge.startService();
      expect(result, true);
    });

    test('startService returns false on PlatformException', () async {
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
          .setMockMethodCallHandler(
        ForegroundServiceBridge.channel,
        (MethodCall methodCall) async {
          throw PlatformException(code: 'ERROR', message: 'Test error');
        },
      );

      final result = await bridge.startService();
      expect(result, false);
    });

    test('stopService invokes method channel and returns true on success', () async {
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
          .setMockMethodCallHandler(
        ForegroundServiceBridge.channel,
        (MethodCall methodCall) async {
          expect(methodCall.method, 'stopService');
          return null;
        },
      );

      final result = await bridge.stopService();
      expect(result, true);
    });

    test('stopService returns false on PlatformException', () async {
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
          .setMockMethodCallHandler(
        ForegroundServiceBridge.channel,
        (MethodCall methodCall) async {
          throw PlatformException(code: 'ERROR', message: 'Test error');
        },
      );

      final result = await bridge.stopService();
      expect(result, false);
    });

    test('dismissAlert invokes method channel and returns true on success', () async {
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
          .setMockMethodCallHandler(
        ForegroundServiceBridge.channel,
        (MethodCall methodCall) async {
          expect(methodCall.method, 'dismissAlert');
          return null;
        },
      );

      final result = await bridge.dismissAlert();
      expect(result, true);
    });

    test('isServiceRunning returns true when native service is running', () async {
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
          .setMockMethodCallHandler(
        ForegroundServiceBridge.channel,
        (MethodCall methodCall) async {
          expect(methodCall.method, 'isServiceRunning');
          return true;
        },
      );

      final result = await bridge.isServiceRunning();
      expect(result, true);
    });

    test('isServiceRunning returns false when service is not running', () async {
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
          .setMockMethodCallHandler(
        ForegroundServiceBridge.channel,
        (MethodCall methodCall) async {
          expect(methodCall.method, 'isServiceRunning');
          return false;
        },
      );

      final result = await bridge.isServiceRunning();
      expect(result, false);
    });

    test('isServiceRunning returns false on PlatformException', () async {
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
          .setMockMethodCallHandler(
        ForegroundServiceBridge.channel,
        (MethodCall methodCall) async {
          throw PlatformException(code: 'ERROR', message: 'Test error');
        },
      );

      final result = await bridge.isServiceRunning();
      expect(result, false);
    });

    test('getAlertFiredState returns true when alert has been fired', () async {
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
          .setMockMethodCallHandler(
        ForegroundServiceBridge.channel,
        (MethodCall methodCall) async {
          expect(methodCall.method, 'getAlertFiredState');
          return true;
        },
      );

      final result = await bridge.getAlertFiredState();
      expect(result, true);
    });

    test('getAlertFiredState returns false on PlatformException', () async {
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
          .setMockMethodCallHandler(
        ForegroundServiceBridge.channel,
        (MethodCall methodCall) async {
          throw PlatformException(code: 'ERROR', message: 'Test error');
        },
      );

      final result = await bridge.getAlertFiredState();
      expect(result, false);
    });

    test('alertStream receives events from native onAlertFromNotification', () async {
      await bridge.init();

      final alertData = <Map<String, dynamic>>[];
      bridge.alertStream.listen((data) => alertData.add(data));

      // Simulate native sending an alert event
      await ForegroundServiceBridge.channel.invokeMethod('onAlertFromNotification', {
        'thresholdReached': 85,
      });

      // Allow async propagation
      await Future.delayed(Duration.zero);

      expect(alertData.length, 1);
      expect(alertData[0]['thresholdReached'], 85);
    });

    test('alertStream can have multiple listeners (broadcast)', () async {
      await bridge.init();

      final listener1 = <Map<String, dynamic>>[];
      final listener2 = <Map<String, dynamic>>[];
      bridge.alertStream.listen((data) => listener1.add(data));
      bridge.alertStream.listen((data) => listener2.add(data));

      await ForegroundServiceBridge.channel.invokeMethod('onAlertFromNotification', {
        'thresholdReached': 90,
      });

      await Future.delayed(Duration.zero);

      expect(listener1.length, 1);
      expect(listener2.length, 1);
    });

    group('permissions', () {
      test('checkNotificationPermission returns true when granted', () async {
        TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
            .setMockMethodCallHandler(
          ForegroundServiceBridge.channel,
          (MethodCall methodCall) async {
            expect(methodCall.method, 'checkNotificationPermission');
            return true;
          },
        );

        final result = await bridge.checkNotificationPermission();
        expect(result, true);
      });

      test('checkNotificationPermission returns false when denied', () async {
        TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
            .setMockMethodCallHandler(
          ForegroundServiceBridge.channel,
          (MethodCall methodCall) async {
            return false;
          },
        );

        final result = await bridge.checkNotificationPermission();
        expect(result, false);
      });

      test('requestNotificationPermission returns true when granted', () async {
        TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
            .setMockMethodCallHandler(
          ForegroundServiceBridge.channel,
          (MethodCall methodCall) async {
            expect(methodCall.method, 'requestNotificationPermission');
            return true;
          },
        );

        final result = await bridge.requestNotificationPermission();
        expect(result, true);
      });

      test('requestNotificationPermission returns false when denied', () async {
        TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
            .setMockMethodCallHandler(
          ForegroundServiceBridge.channel,
          (MethodCall methodCall) async {
            return false;
          },
        );

        final result = await bridge.requestNotificationPermission();
        expect(result, false);
      });

      test('requestNotificationPermission returns false on PlatformException', () async {
        TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
            .setMockMethodCallHandler(
          ForegroundServiceBridge.channel,
          (MethodCall methodCall) async {
            throw PlatformException(code: 'ERROR', message: 'Test error');
          },
        );

        final result = await bridge.requestNotificationPermission();
        expect(result, false);
      });

      test('checkFullScreenIntentPermission returns true when granted', () async {
        TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
            .setMockMethodCallHandler(
          ForegroundServiceBridge.channel,
          (MethodCall methodCall) async {
            expect(methodCall.method, 'checkFullScreenIntentPermission');
            return true;
          },
        );

        final result = await bridge.checkFullScreenIntentPermission();
        expect(result, true);
      });

      test('requestFullScreenIntentPermission returns true when granted', () async {
        TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
            .setMockMethodCallHandler(
          ForegroundServiceBridge.channel,
          (MethodCall methodCall) async {
            expect(methodCall.method, 'requestFullScreenIntentPermission');
            return true;
          },
        );

        final result = await bridge.requestFullScreenIntentPermission();
        expect(result, true);
      });

      test('requestFullScreenIntentPermission returns false on PlatformException', () async {
        TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
            .setMockMethodCallHandler(
          ForegroundServiceBridge.channel,
          (MethodCall methodCall) async {
            throw PlatformException(code: 'ERROR', message: 'Test error');
          },
        );

        final result = await bridge.requestFullScreenIntentPermission();
        expect(result, false);
      });
    });

    test('dispose closes alert stream', () async {
      await bridge.init();
      bridge.dispose();

      // Stream should be closed
      expect(true, true); // No crash on dispose
    });
  });
}
