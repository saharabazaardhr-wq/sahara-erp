import 'models.dart';

/// In-memory cart (scaffold). A production app would persist this.
class Cart {
  static final List<CartLine> lines = [];

  static void add(Product p) {
    final existing = lines.where((l) => l.product.id == p.id).toList();
    if (existing.isNotEmpty) {
      existing.first.qty += 1;
    } else {
      lines.add(CartLine(p, 1));
    }
  }

  static double get total =>
      lines.fold(0, (s, l) => s + (l.product.sellingPrice ?? 0) * l.qty);

  static void clear() => lines.clear();
}
