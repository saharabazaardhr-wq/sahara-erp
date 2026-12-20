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
  static Map<String, String> _headers() {
    final h = {'Content-Type': 'application/json'};
    if (Session.token.isNotEmpty) h['Authorization'] = 'Bearer ${Session.token}';
    return h;
  }

  static Future<List<Delivery>> myDeliveries({String? status}) async {
    final s = status == null ? '' : '&status=$status';
    final uri = Uri.parse('${Session.baseUrl}/deliveries?mine=true&page=0&size=50$s');
    final res = await http.get(uri, headers: _headers());
    if (res.statusCode != 200) throw ApiException(_err(res));
    final body = jsonDecode(res.body) as Map<String, dynamic>;
    final content = (body['content'] as List).cast<Map<String, dynamic>>();
    return content.map(Delivery.fromJson).toList();
  }

  static Future<Delivery> updateStatus(String id, String status, {String? proofUrl}) async {
    final uri = Uri.parse('${Session.baseUrl}/deliveries/$id/status');
    final payload = {'status': status, if (proofUrl != null) 'proofUrl': proofUrl};
    final res = await http.post(uri, headers: _headers(), body: jsonEncode(payload));
    if (res.statusCode != 200) throw ApiException(_err(res));
    return Delivery.fromJson(jsonDecode(res.body) as Map<String, dynamic>);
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
