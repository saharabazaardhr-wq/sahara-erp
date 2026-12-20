package in.saharabazaar.erp.orders;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Customer order header — maps to ord.customer_order (V015, §4.17). */
@Entity
@Table(schema = "ord", name = "customer_order")
@Getter
@Setter
public class CustomerOrder extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "document_no", nullable = false)
    private String documentNo;

    // ONLINE, B2B, STORE
    @Column(name = "channel", nullable = false)
    private String channel = "ONLINE";

    @Column(name = "customer_id")
    private UUID customerId;

    @Column(name = "store_id")
    private UUID storeId;

    @Column(name = "order_date", nullable = false)
    private LocalDate orderDate = LocalDate.now();

    // DRAFT, PLACED, RESERVED, PICKING, PACKED, DISPATCHED, DELIVERED, CANCELLED, RETURNED
    @Column(name = "status", nullable = false)
    private String status = "PLACED";

    // PICKUP, DELIVERY
    @Column(name = "delivery_type", nullable = false)
    private String deliveryType = "DELIVERY";

    @Column(name = "delivery_slot")
    private String deliverySlot;

    @Column(name = "subtotal", nullable = false)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "discount_amount", nullable = false)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "tax_amount", nullable = false)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "payment_status", nullable = false)
    private String paymentStatus = "UNPAID";

    @Column(name = "idempotency_key")
    private String idempotencyKey;

    @Column(name = "notes")
    private String notes;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderLine> lines = new ArrayList<>();

    public void addLine(OrderLine l) { l.setOrder(this); lines.add(l); }
}
