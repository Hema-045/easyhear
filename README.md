# AI Hearing Assistant (MVP)

Minimal scaffold for the Android (Flutter + Kotlin) MVP that streams live PCM audio to a Bluetooth headset.

Next steps:

- Implement `AudioRecordManager` and `AudioTrackManager` for low-latency PCM streaming.
- Implement `BluetoothController` to ensure audio routing to the headset.
- Wire MethodChannel in `MainActivity.kt` to start/stop the foreground service.

Run (once Flutter project created):

```bash
flutter pub get
flutter run
```
