import 'package:flutter/material.dart';
import '../models/audio_state.dart';

class StatusCard extends StatelessWidget {
  final AudioStatus state;
  const StatusCard({super.key, required this.state});

  String _text() {
    switch (state) {
      case AudioStatus.Streaming:
        return 'Streaming';
      case AudioStatus.BluetoothDisconnected:
        return 'Bluetooth: Disconnected';
      case AudioStatus.PermissionDenied:
        return 'Permission Denied';
      case AudioStatus.Error:
        return 'Error';
      case AudioStatus.Idle:
      default:
        return 'Stopped';
    }
  }

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(12.0),
        child: Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            const Text('Bluetooth:'),
            Text(_text(), style: const TextStyle(fontWeight: FontWeight.bold)),
          ],
        ),
      ),
    );
  }
}
