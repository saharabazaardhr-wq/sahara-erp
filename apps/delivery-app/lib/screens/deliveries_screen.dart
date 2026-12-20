import 'package:flutter/material.dart';
import '../api.dart';
import '../models.dart';
import '../session.dart';

class DeliveriesScreen extends StatefulWidget {
  const DeliveriesScreen({super.key});
  @override
  State<DeliveriesScreen> createState() => _DeliveriesScreenState();
}

class _DeliveriesScreenState extends State<DeliveriesScreen> {
  List<Delivery> _items = [];
  bool _loading = false;
  String? _error;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() { _loading = true; _error = null; });
    try {
      final items = await Api.myDeliveries();
      setState(() => _items = items);
    } catch (e) {
      setState(() => _error = e.toString());
    } finally {
      setState(() => _loading = false);
    }
  }

  Future<void> _advance(Delivery d, String status) async {
    try {
      await Api.updateStatus(d.id, status);
      _load();
    } catch (e) {
      ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.toString())));
    }
  }

  String? _next(String status) => switch (status) {
        'ASSIGNED' => 'PICKED_UP',
        'PICKED_UP' => 'EN_ROUTE',
        'EN_ROUTE' => 'DELIVERED',
        _ => null,
      };

  Future<void> _settings() async {
    final base = TextEditingController(text: Session.baseUrl);
    final token = TextEditingController(text: Session.token);
    await showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Settings'),
        content: Column(mainAxisSize: MainAxisSize.min, children: [
          TextField(controller: base, decoration: const InputDecoration(labelText: 'API base URL')),
          TextField(controller: token, decoration: const InputDecoration(labelText: 'Bearer token')),
        ]),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('Cancel')),
          FilledButton(onPressed: () {
            Session.baseUrl = base.text.trim();
            Session.token = token.text.trim();
            Navigator.pop(ctx);
          }, child: const Text('Save')),
        ],
      ),
    );
    _load();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('My Deliveries'),
        actions: [IconButton(icon: const Icon(Icons.settings), onPressed: _settings)],
      ),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : _error != null
              ? Center(child: Padding(padding: const EdgeInsets.all(24), child: Text(_error!)))
              : RefreshIndicator(
                  onRefresh: _load,
                  child: _items.isEmpty
                      ? ListView(children: const [SizedBox(height: 200), Center(child: Text('No deliveries assigned.'))])
                      : ListView.separated(
                          itemCount: _items.length,
                          separatorBuilder: (_, __) => const Divider(height: 1),
                          itemBuilder: (_, i) {
                            final d = _items[i];
                            final next = _next(d.status);
                            return ListTile(
                              title: Text('Order ${d.orderId.substring(0, 8)}…'),
                              subtitle: Text('Status: ${d.status}'),
                              trailing: next == null
                                  ? const Icon(Icons.check_circle, color: Colors.green)
                                  : FilledButton(onPressed: () => _advance(d, next), child: Text(next.replaceAll('_', ' '))),
                            );
                          },
                        ),
                ),
    );
  }
}
