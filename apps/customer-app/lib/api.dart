import 'dart:convert';
import 'package:http/http.dart' as http;
import 'models.dart';
import 'session.dart';

class ApiException implements Exception {
  final String message;
  ApiException(this.message);
  @override
  String toString() => message;
}

class Api {
  static Map<String, String> _headers({bool write = false}) {
    final h = {'Content-Type': 'application/json'};
    if (Session.token.isNotEmpty) h['Authorization'] = 'Bearer ${Session.token}';
    if (write) h['Idempotency-Key'] = DateTime.now().microsecondsSinceEpoch.toString();
    return h;
  }

  static Future<List<Product>> products({String q = ''}) async {
    final uri = Uri.parse('${Session.baseUrl}/products?q=$q&page=0&size=40');
    final res = await http.get(uri, headers: _headers());
    if (res.statusCode != 200) throw ApiException(_err(res));
    final body = jsonDecode(res.body) as Map<String, dynamic>;
    final content = (body['content'] as List).cast<Map<String, dynamic>>();
    return content.map(Product.fromJson).toList();
  }

  static Future<Order> createOrder(List<CartLine> lines) async {
    final uri = Uri.parse('${Session.baseUrl}/orders');
    final payload = {
      'channel': 'ONLINE',
      'storeId': Session.storeId,
      'deliveryType': 'DELIVERY',
      'lines': lines
          .map((l) => {
                'productId': l.product.id,
                'uomId': l.product.baseUomId,
                'qty': l.qty,
                'unitPrice': l.product.sellingPrice ?? 0,
              })
          .toList(),
    };
    final res = await http.post(uri, headers: _headers(write: true), body: jsonEncode(payload));
    if (res.statusCode != 200 && res.statusCode != 201) throw ApiException(_err(res));
    return Order.fromJson(jsonDecode(res.body) as Map<String, dynamic>);
  }

  static Future<Order> order(String id) async {
    final res = await http.get(Uri.parse('${Session.baseUrl}/orders/$id'), headers: _headers());
    if (res.statusCode != 200) throw ApiException(_err(res));
    return Order.fromJson(jsonDecode(res.body) as Map<String, dynamic>);
  }

  static String _err(http.Response res) {
    try {
      final m = jsonDecode(res.body) as Map<String, dynamic>;
      return (m['message'] as String?) ?? 'API error ${res.statusCode}';
    } catch (_) {
      return 'API error ${res.statusCode}';
    }
  }
}
