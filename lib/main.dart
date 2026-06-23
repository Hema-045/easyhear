import 'package:flutter/material.dart';
import 'screens/home_screen.dart';
import 'viewmodels/audio_viewmodel.dart';

void main() {
  runApp(const MyApp());
}

class MyApp extends StatelessWidget {
  const MyApp({super.key});

  @override
  Widget build(BuildContext context) {
    final audioViewModel = AudioViewModel();

    return MaterialApp(
      title: 'AI Hearing Assistant',
      theme: ThemeData(primarySwatch: Colors.blue),
      home: HomeScreen(viewModel: audioViewModel),
    );
  }
}
