package in.saharabazaar.erp.orders.dto;

import in.saharabazaar.erp.orders.CustomerOrder;
import in.saharabazaar.erp.orders.Delivery;
import in.saharabazaar.erp.orders.OrderLine;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class OrderDtos {
    private OrderDtos() {}

    public record CreateOrderRequest(
            String channel,
            UUID customerId,
            @NotNull UUID storeId,
            String deliveryType,
            String deliverySlot,
            String notes,
            @NotEmpty @Valid List<Line> lines
    ) {
        public record Line(
                @NotNull UUID productId,
                @NotNull UUID uomId,
                @NotNull @Positive BigDecimal qty,
                @NotNull BigDecimal unitPrice,
                BigDecimal discountAmount,
                BigDecimal taxAmount
        ) {}
    }

    public record OrderResponse(
            UUID id, String documentNo, String channel, UUID customerId, UUID storeId,
            String status, String deliveryType, BigDecimal totalAmount, String paymentStatus,
            List<LineResponse> lines, Integer version) {

        public record LineResponse(int lineNo, UUID productId, BigDecimal qty, BigDecimal unitPrice,
                                   BigDecimal lineNet, BigDecimal reservedQty, String status) {}

        public static OrderResponse from(CustomerOrder o) {
            List<LineResponse> lines = o.getLines().stream()
                    .sorted((a, b) -> Integer.compare(a.getLineNo(), b.getLineNo()))
                    .map(OrderResponse::line).toList();
            return new OrderResponse(o.getId(), o.getDocumentNo(), o.getChannel(), o.getCustomerId(),
                    o.getStoreId(), o.getStatus(), o.getDeliveryType(), o.getTotalAmount(),
                    o.getPaymentStatus(), lines, o.getVersion());
        }
        private static LineResponse line(OrderLine l) {
            return new LineResponse(l.getLineNo(), l.getProductId(), l.getQty(), l.getUnitPrice(),
                    l.getLineNet(), l.getReservedQty(), l.getStatus());
        }
    }

    public record DeliveryResponse(UUID id, UUID orderId, UUID riderId, String status,
                                   Instant pickedUpAt, Instant deliveredAt) {
        public static DeliveryResponse from(Delivery d) {
            return new DeliveryResponse(d.getId(), d.getOrderId(), d.getRiderId(), d.getStatus(),
                    d.getPickedUpAt(), d.getDeliveredAt());
        }
    }

    public record AssignRiderRequest(@NotNull UUID riderId) {}
}
