class Product {
  final String id;
  final String sku;
  final String name;
  final String baseUomId;
  final double? sellingPrice;
  final String status;

  Product({
    required this.id,
    required this.sku,
    required this.name,
    required this.baseUomId,
    required this.sellingPrice,
    required this.status,
  });

  factory Product.fromJson(Map<String, dynamic> j) => Product(
        id: j['id'] as String,
        sku: j['sku'] as String,
        name: j['name'] as String,
        baseUomId: j['baseUomId'] as String,
        sellingPrice: (j['sellingPrice'] as num?)?.toDouble(),
        status: j['status'] as String,
      );
}

class CartLine {
  final Product product;
  int qty;
  CartLine(this.product, this.qty);
}

class Order {
  final String id;
  final String documentNo;
  final String status;
  final double totalAmount;

  Order({required this.id, required this.documentNo, required this.status, required this.totalAmount});

  factory Order.fromJson(Map<String, dynamic> j) => Order(
        id: j['id'] as String,
        documentNo: j['documentNo'] as String,
        status: j['status'] as String,
        totalAmount: (j['totalAmount'] as num?)?.toDouble() ?? 0,
      );
}
