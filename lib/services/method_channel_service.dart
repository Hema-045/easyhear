import 'package:flutter/services.dart';
import '../models/audio_state.dart';

typedef StatusCallback = void Function(AudioStatus);

class MethodChannelService {
  static const MethodChannel _channel =
      MethodChannel('ai_hearing_channel');

  StatusCallback? _onStatus;

  void subscribe(StatusCallback cb) {
    _onStatus = cb;
    _channel.setMethodCallHandler(_handleCall);
  }

  Future<dynamic> _handleCall(MethodCall call) async {
    if (call.method == 'status') {
      final String s =
          call.arguments as String? ?? 'idle';

      _onStatus?.call(_fromString(s));
    }

    return null;
  }

  Future<void> start() async {
    await _channel.invokeMethod('start');
  }

  Future<void> stop() async {
    await _channel.invokeMethod('stop');
  }

  Future<void> setGain(double gain) async {
    await _channel.invokeMethod(
      'setGain',
      {
        'gain': gain,
      },
    );
  }

  Future<void> setNoiseReduction(
    bool enabled,
  ) async {
    await _channel.invokeMethod(
      'setNoiseReduction',
      {
        'enabled': enabled,
      },
    );
  }

  Future<void> setNoiseReductionIntensity(double intensity) async {
    // debug: print to console so we can trace slider events
    print('MethodChannelService: setNoiseReductionIntensity -> $intensity');
    await _channel.invokeMethod('setNoiseReductionIntensity', {
      'intensity': intensity,
    });
  }

  Future<void> setNoiseReductionMode(int mode) async {
    print('MethodChannelService: setNoiseReductionMode -> $mode');
    await _channel.invokeMethod('setNoiseReductionMode', {
      'mode': mode,
    });
  }

  Future<int> getProcessingLatency() async {
    final res = await _channel.invokeMethod('getProcessingLatency');
    return (res as num).toInt();
  }

  Future<Map<dynamic, dynamic>> getBluetoothStatus() async {
    return await _channel.invokeMethod('getBluetoothStatus');
  }

  Future<String> getCurrentDevice() async {
    return await _channel.invokeMethod(
          'getCurrentDevice',
        ) ??
        "No Device";
  }

  Future<List<dynamic>> getPairedDevices() async {
    return await _channel.invokeMethod(
          'getPairedDevices',
        ) ??
        [];
  }

  Future<bool> isBluetoothConnected() async {
    return await _channel.invokeMethod(
          'isBluetoothConnected',
        ) ??
        false;
  }

  void dispose() {
    _onStatus = null;
    _channel.setMethodCallHandler(null);
  }

  AudioStatus _fromString(String s) {
    switch (s) {
      case 'streaming':
        return AudioStatus.Streaming;

      case 'bluetooth_disconnected':
        return AudioStatus.BluetoothDisconnected;

      case 'permission_denied':
        return AudioStatus.PermissionDenied;

      case 'error':
        return AudioStatus.Error;

      default:
        return AudioStatus.Idle;
    }
  }
}