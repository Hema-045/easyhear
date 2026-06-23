import 'package:flutter/foundation.dart';
import 'dart:async';
import '../models/audio_state.dart';
import '../services/method_channel_service.dart';

class AudioViewModel {
  final MethodChannelService _channel =
      MethodChannelService();

  final ValueNotifier<AudioStatus> audioState =
      ValueNotifier(AudioStatus.Idle);

  final ValueNotifier<String> currentDevice =
      ValueNotifier("Loading...");

  final ValueNotifier<int> processingLatencyMs = ValueNotifier(0);

  final ValueNotifier<double> suppressionIntensity = ValueNotifier(0.5);

  final ValueNotifier<List<dynamic>> pairedDevices =
      ValueNotifier([]);

  final ValueNotifier<bool> bluetoothConnected =
      ValueNotifier(false);

  void init() {
    _channel.subscribe((status) {
      audioState.value = status;
    });

    loadBluetoothInfo();

    // periodically update processing latency and bluetooth status
    _pollTimer = Timer.periodic(const Duration(milliseconds: 500), (_) async {
      try {
        final latency = await _channel.getProcessingLatency();
        processingLatencyMs.value = latency;

        final bt = await _channel.getBluetoothStatus();
        bluetoothConnected.value = bt['connected'] ?? false;
        currentDevice.value = bt['device'] ?? 'No Device';
      } catch (_) {}
    });
  }

  Timer? _pollTimer;

  Future<void> loadBluetoothInfo() async {
    try {
      bluetoothConnected.value =
          await _channel.isBluetoothConnected();

      currentDevice.value =
          await _channel.getCurrentDevice();

      pairedDevices.value =
          await _channel.getPairedDevices();
    } catch (_) {}
  }

  Future<void> start() async {
    audioState.value =
        AudioStatus.Streaming;

    await _channel.start();
  }

  Future<void> stop() async {
    await _channel.stop();

    audioState.value =
        AudioStatus.Idle;
  }

  Future<void> setGain(
    double gain,
  ) async {
    await _channel.setGain(gain);
  }

  Future<void> setNoiseReduction(
    bool enabled,
  ) async {
    await _channel.setNoiseReduction(
      enabled,
    );
  }

  Future<void> setNoiseReductionIntensity(double intensity) async {
    suppressionIntensity.value = intensity;
    await _channel.setNoiseReductionIntensity(intensity);
  }

  Future<void> setNoiseReductionMode(int mode) async {
    await _channel.setNoiseReductionMode(mode);
  }

  void dispose() {
    audioState.dispose();
    currentDevice.dispose();
    pairedDevices.dispose();
    bluetoothConnected.dispose();
    processingLatencyMs.dispose();
    suppressionIntensity.dispose();
    _pollTimer?.cancel();
    _channel.dispose();
  }
}