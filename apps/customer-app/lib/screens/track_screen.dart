import 'package:flutter/material.dart';
import '../api.dart';
import '../models.dart';

class TrackScreen extends StatefulWidget {
  final String orderId;
  final String documentNo;
  const TrackScreen({super.key, required this.orderId, required this.documentNo});
  @override
  State<TrackScreen> createState() => _TrackScreenState();
}

class _TrackScreenState extends State<TrackScreen> {
  Order? _order;
  String? _error;

  @override
  void initState() {
    super.initState();
    _refresh();
  }

  Future<void> _refresh() async {
    try {
      final o = await Api.order(widget.orderId);
      setState(() => _order = o);
    } catch (e) {
      setState(() => _error = e.toString());
    }
  }

  @override
  Widget build(BuildContext context) {
    final steps = ['PLACED', 'RESERVED', 'PICKING', 'PACKED', 'DISPATCHED', 'DELIVERED'];
    final current = _order?.status ?? 'PLACED';
    final idx = steps.indexOf(current);
    return Scaffold(
      appBar: AppBar(title: Text('Order ${widget.documentNo}')),
      body: _error != null
          ? Center(child: Text(_error!))
          : RefreshIndicator(
              onRefresh: _refresh,
              child: ListView(
                padding: const EdgeInsets.all(16),
                children: [
                  Text('Status: $current', style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
                  const SizedBox(height: 16),
                  ...steps.asMap().entries.map((e) {
                    final done = idx >= 0 && e.key <= idx;
                    return ListTile(
                      leading: Icon(done ? Icons.check_circle : Icons.radio_button_unchecked,
                          color: done ? Colors.green : Colors.grey),
                      title: Text(e.value),
                    );
                  }),
                  const SizedBox(height: 16),
                  const Text('Pull down to refresh.'),
                ],
              ),
            ),
    );
  }
}
