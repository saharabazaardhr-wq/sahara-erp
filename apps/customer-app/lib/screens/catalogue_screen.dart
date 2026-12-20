import 'package:flutter/material.dart';
import '../api.dart';
import '../cart.dart';
import '../models.dart';
import 'cart_screen.dart';
import 'settings_dialog.dart';

class CatalogueScreen extends StatefulWidget {
  const CatalogueScreen({super.key});
  @override
  State<CatalogueScreen> createState() => _CatalogueScreenState();
}

class _CatalogueScreenState extends State<CatalogueScreen> {
  List<Product> _items = [];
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
      final items = await Api.products();
      setState(() => _items = items);
    } catch (e) {
      setState(() => _error = e.toString());
    } finally {
      setState(() => _loading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Sahara Bazaar'),
        actions: [
          IconButton(icon: const Icon(Icons.settings), onPressed: () async {
            await showSettings(context);
            _load();
          }),
          IconButton(
            icon: const Icon(Icons.shopping_cart),
            onPressed: () async {
              await Navigator.push(context, MaterialPageRoute(builder: (_) => const CartScreen()));
              setState(() {});
            },
          ),
        ],
      ),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : _error != null
              ? Center(child: Padding(padding: const EdgeInsets.all(24), child: Text(_error!)))
              : RefreshIndicator(
                  onRefresh: _load,
                  child: ListView.separated(
                    itemCount: _items.length,
                    separatorBuilder: (_, __) => const Divider(height: 1),
                    itemBuilder: (_, i) {
                      final p = _items[i];
                      return ListTile(
                        title: Text(p.name),
                        subtitle: Text(p.sku),
                        trailing: Row(mainAxisSize: MainAxisSize.min, children: [
                          Text(p.sellingPrice != null ? '₹${p.sellingPrice}' : '—'),
                          const SizedBox(width: 8),
                          IconButton(
                            icon: const Icon(Icons.add_circle),
                            onPressed: p.status == 'ACTIVE'
                                ? () {
                                    Cart.add(p);
                                    ScaffoldMessenger.of(context).showSnackBar(
                                        SnackBar(content: Text('Added ${p.sku}'), duration: const Duration(milliseconds: 700)));
                                  }
                                : null,
                          ),
                        ]),
                      );
                    },
                  ),
                ),
    );
  }
}
