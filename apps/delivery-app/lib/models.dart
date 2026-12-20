class Delivery {
  final String id;
  final String orderId;
  final String status;

  Delivery({required this.id, required this.orderId, required this.status});

  factory Delivery.fromJson(Map<String, dynamic> j) => Delivery(
        id: j['id'] as String,
        orderId: j['orderId'] as String,
        status: j['status'] as String,
      );
}
