import 'package:flutter/material.dart';
import '../api.dart';
import '../cart.dart';
import 'track_screen.dart';

class CartScreen extends StatefulWidget {
  const CartScreen({super.key});
  @override
  State<CartScreen> createState() => _CartScreenState();
}

class _CartScreenState extends State<CartScreen> {
  bool _placing = false;
  String? _error;

  Future<void> _placeOrder() async {
    setState(() { _placing = true; _error = null; });
    try {
      final order = await Api.createOrder(Cart.lines);
      Cart.clear();
      if (!mounted) return;
      Navigator.pushReplacement(
        context,
        MaterialPageRoute(builder: (_) => TrackScreen(orderId: order.id, documentNo: order.documentNo)),
      );
    } catch (e) {
      setState(() => _error = e.toString());
    } finally {
      if (mounted) setState(() => _placing = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Cart')),
      body: Cart.lines.isEmpty
          ? const Center(child: Text('Cart is empty'))
          : Column(
              children: [
                Expanded(
                  child: ListView(
                    children: Cart.lines.map((l) {
                      return ListTile(
                        title: Text(l.product.name),
                        subtitle: Text(l.product.sku),
                        trailing: Row(mainAxisSize: MainAxisSize.min, children: [
                          IconButton(icon: const Icon(Icons.remove), onPressed: () {
                            setState(() { l.qty = l.qty > 1 ? l.qty - 1 : 1; });
                          }),
                          Text('${l.qty}'),
                          IconButton(icon: const Icon(Icons.add), onPressed: () => setState(() => l.qty++)),
                        ]),
                      );
                    }).toList(),
                  ),
                ),
                if (_error != null) Padding(padding: const EdgeInsets.all(12), child: Text(_error!, style: const TextStyle(color: Colors.red))),
                Padding(
                  padding: const EdgeInsets.all(16),
                  child: Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Text('Total: ₹${Cart.total.toStringAsFixed(2)}', style: const TextStyle(fontWeight: FontWeight.bold)),
                      FilledButton(
                        onPressed: _placing ? null : _placeOrder,
                        child: _placing ? const Text('Placing…') : const Text('Place order'),
                      ),
                    ],
                  ),
                ),
              ],
            ),
    );
  }
}
