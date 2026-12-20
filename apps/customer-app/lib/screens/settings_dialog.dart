import 'package:flutter/material.dart';
import '../session.dart';

Future<void> showSettings(BuildContext context) {
  final base = TextEditingController(text: Session.baseUrl);
  final token = TextEditingController(text: Session.token);
  final store = TextEditingController(text: Session.storeId);
  return showDialog(
    context: context,
    builder: (ctx) => AlertDialog(
      title: const Text('Settings'),
      content: SingleChildScrollView(
        child: Column(mainAxisSize: MainAxisSize.min, children: [
          TextField(controller: base, decoration: const InputDecoration(labelText: 'API base URL')),
          TextField(controller: token, decoration: const InputDecoration(labelText: 'Bearer token')),
          TextField(controller: store, decoration: const InputDecoration(labelText: 'Store id')),
        ]),
      ),
      actions: [
        TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('Cancel')),
        FilledButton(
          onPressed: () {
            Session.baseUrl = base.text.trim();
            Session.token = token.text.trim();
            Session.storeId = store.text.trim();
            Navigator.pop(ctx);
          },
          child: const Text('Save'),
        ),
      ],
    ),
  );
}
