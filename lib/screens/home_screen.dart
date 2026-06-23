import 'package:flutter/material.dart';
import 'package:permission_handler/permission_handler.dart';

import '../viewmodels/audio_viewmodel.dart';
import '../widgets/status_card.dart';

class HomeScreen extends StatefulWidget {
  final AudioViewModel viewModel;

  const HomeScreen({
    super.key,
    required this.viewModel,
  });

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  double gain = 1.0;

  bool noiseReduction = true;
  int noiseMode = 1;
  

  @override
  void initState() {
    super.initState();
    widget.viewModel.init();
  }

  @override
  void dispose() {
    widget.viewModel.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text("AI Hearing Assistant"),
      ),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(16),
        child: Column(
          children: [

            ValueListenableBuilder(
              valueListenable: widget.viewModel.audioState,
              builder: (context, value, _) {
                return StatusCard(
                  state: value,
                );
              },
            ),

            const SizedBox(height: 20),

            Card(
              child: Padding(
                padding: const EdgeInsets.all(16),
                child: Column(
                  children: [

                    const Text(
                      "Amplification",
                      style: TextStyle(
                        fontSize: 18,
                        fontWeight:
                            FontWeight.bold,
                      ),
                    ),

                    Slider(
                      min: 1,
                      max: 5,
                      divisions: 4,
                      value: gain,
                      label:
                          "${gain.toStringAsFixed(1)}x",
                      onChanged: (value) async {
                        setState(() {
                          gain = value;
                        });

                        await widget.viewModel
                            .setGain(value);
                      },
                    ),

                    Text(
                      "Current Gain: ${gain.toStringAsFixed(1)}x",
                    ),
                  ],
                ),
              ),
            ),

            const SizedBox(height: 10),

            Card(
              child: Padding(
                padding: const EdgeInsets.all(16),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    const Text(
                      "Noise Reduction",
                      style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold),
                    ),

                    SwitchListTile(
                      title: const Text("Enabled"),
                      value: noiseReduction,
                      onChanged: (value) async {
                        setState(() => noiseReduction = value);
                        await widget.viewModel.setNoiseReduction(value);
                      },
                    ),

                    const SizedBox(height: 8),

                    Text("Intensity: ${(widget.viewModel.suppressionIntensity.value * 100).toInt()}%"),
                    Slider(
                      min: 0,
                      max: 100,
                      divisions: 100,
                      value: (widget.viewModel.suppressionIntensity.value * 100).toDouble(),
                      onChanged: (v) async {
                        final dv = v / 100.0;
                        widget.viewModel.suppressionIntensity.value = dv;
                        setState(() {});
                        print('HomeScreen: slider changed -> $dv');
                        await widget.viewModel.setNoiseReductionIntensity(dv);
                      },
                    ),

                    const SizedBox(height: 8),

                    Row(
                      children: [
                        const Text("Mode:"),
                        const SizedBox(width: 8),
                        DropdownButton<int>(
                          value: noiseMode,
                          items: const [
                            DropdownMenuItem(value: 0, child: Text('Low')),
                            DropdownMenuItem(value: 1, child: Text('Medium')),
                            DropdownMenuItem(value: 2, child: Text('High')),
                          ],
                          onChanged: (m) async {
                            if (m == null) return;
                            setState(() => noiseMode = m);
                            await widget.viewModel.setNoiseReductionMode(m);
                          },
                        ),
                        const SizedBox(width: 16),
                        ValueListenableBuilder<int>(
                          valueListenable: widget.viewModel.processingLatencyMs,
                          builder: (context, latency, _) => Text('Latency: ${latency} ms'),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
            ),


            const SizedBox(height: 20),

            ElevatedButton(
              onPressed: () async {

                var mic =
                    await Permission.microphone
                        .request();

                if (!mic.isGranted) {
                  ScaffoldMessenger.of(context)
                      .showSnackBar(
                    const SnackBar(
                      content: Text(
                        "Microphone permission required",
                      ),
                    ),
                  );
                  return;
                }

                await widget.viewModel.start();
              },
              child: const Text("START"),
            ),

            const SizedBox(height: 10),

            ElevatedButton(
              onPressed: () async {
                await widget.viewModel.stop();
              },
              child: const Text("STOP"),
            ),

            const SizedBox(height: 10),
          ],
        ),
      ),
    );
  }
}