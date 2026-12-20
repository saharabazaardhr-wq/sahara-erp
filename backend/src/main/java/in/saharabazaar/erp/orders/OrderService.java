package in.saharabazaar.erp.orders;

import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.inventory.InventoryService;
import in.saharabazaar.erp.inventory.StockMovement;
import in.saharabazaar.erp.inventory.StockStatus;
import in.saharabazaar.erp.orders.dto.OrderDtos.CreateOrderRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Order lifecycle (§4.17). Placing an order reserves stock; dispatch converts
 * the reservation into a sale; cancel releases it. All stock change flows
 * through the immutable ledger (§8.4): RESERVE/UNRESERVE/SALE movements.
 */
@Service
public class OrderService {

    private final CustomerOrderRepository orders;
    private final DeliveryRepository deliveries;
    private final InventoryService inventory;

    public OrderService(CustomerOrderRepository orders, DeliveryRepository deliveries,
                        InventoryService inventory) {
        this.orders = orders;
        this.deliveries = deliveries;
        this.inventory = inventory;
    }

    @Transactional(readOnly = true)
    public Page<CustomerOrder> list(UUID companyId, String status, UUID customerId, Pageable p) {
        return orders.search(companyId, status, customerId, p);
    }

    @Transactional(readOnly = true)
    public CustomerOrder get(UUID companyId, UUID id) {
        return orders.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Order not found: " + id));
    }

    @Transactional
    public CustomerOrder create(UUID companyId, UUID actorId, CreateOrderRequest req, String idemKey) {
        CustomerOrder o = new CustomerOrder();
        o.setCompanyId(companyId);
        o.setDocumentNo(orders.nextDocumentNo(companyId, req.storeId()));
        if (req.channel() != null) o.setChannel(req.channel());
        o.setCustomerId(req.customerId());
        o.setStoreId(req.storeId());
        if (req.deliveryType() != null) o.setDeliveryType(req.deliveryType());
        o.setDeliverySlot(req.deliverySlot());
        o.setNotes(req.notes());
        o.setIdempotencyKey(idemKey);
        o.setCreatedBy(actorId);
        o.setUpdatedBy(actorId);

        BigDecimal subtotal = BigDecimal.ZERO, discount = BigDecimal.ZERO, tax = BigDecimal.ZERO;
        int lineNo = 1;
        for (CreateOrderRequest.Line l : req.lines()) {
            OrderLine line = new OrderLine();
            line.setLineNo(lineNo++);
            line.setProductId(l.productId());
            line.setUomId(l.uomId());
            line.setQty(l.qty());
            line.setUnitPrice(l.unitPrice());
            line.setDiscountAmount(nz(l.discountAmount()));
            line.setTaxAmount(nz(l.taxAmount()));
            line.setStatus("ORDERED");
            o.addLine(line);
            subtotal = subtotal.add(l.qty().multiply(l.unitPrice()));
            discount = discount.add(nz(l.discountAmount()));
            tax = tax.add(nz(l.taxAmount()));
        }
        o.setSubtotal(subtotal);
        o.setDiscountAmount(discount);
        o.setTaxAmount(tax);
        o.setTotalAmount(subtotal.subtract(discount).add(tax));
        o.setStatus("PLACED");
        CustomerOrder saved = orders.save(o);

        // Reserve stock for each line (RESERVE → RESERVED status).
        for (OrderLine line : saved.getLines()) {
            move(companyId, saved.getStoreId(), line.getProductId(), line.getUomId(),
                    line.getQty(), StockStatus.RESERVED, "RESERVE", saved.getId(), line.getId(), actorId);
            line.setReservedQty(line.getQty());
            line.setStatus("RESERVED");
        }
        saved.setStatus("RESERVED");
        return orders.save(saved);
    }

    private static final Set<String> CANCELLABLE = Set.of("PLACED", "RESERVED", "PICKING", "PACKED");

    @Transactional
    public CustomerOrder cancel(UUID companyId, UUID id, UUID actorId) {
        CustomerOrder o = get(companyId, id);
        if (!CANCELLABLE.contains(o.getStatus())) {
            throw new IllegalArgumentException("Order in status " + o.getStatus() + " cannot be cancelled");
        }
        for (OrderLine line : o.getLines()) {
            if (line.getReservedQty() != null && line.getReservedQty().signum() > 0) {
                move(companyId, o.getStoreId(), line.getProductId(), line.getUomId(),
                        line.getReservedQty().negate(), StockStatus.RESERVED, "UNRESERVE",
                        o.getId(), line.getId(), actorId);
                line.setReservedQty(BigDecimal.ZERO);
                line.setStatus("CANCELLED");
            }
        }
        o.setStatus("CANCELLED");
        o.setUpdatedBy(actorId);
        return orders.save(o);
    }

    @Transactional
    public CustomerOrder transition(UUID companyId, UUID id, String to, UUID actorId) {
        CustomerOrder o = get(companyId, id);
        if (!List.of("PICKING", "PACKED").contains(to)) {
            throw new IllegalArgumentException("Use dispatch/cancel for terminal transitions; got " + to);
        }
        if ("PICKING".equals(to)) o.getLines().forEach(l -> { l.setPickedQty(l.getQty()); l.setStatus("PICKED"); });
        o.setStatus(to);
        o.setUpdatedBy(actorId);
        return orders.save(o);
    }

    /** Dispatch: convert reservation to a sale and create the delivery assignment. */
    @Transactional
    public CustomerOrder dispatch(UUID companyId, UUID id, UUID actorId) {
        CustomerOrder o = get(companyId, id);
        if (!Set.of("RESERVED", "PICKING", "PACKED").contains(o.getStatus())) {
            throw new IllegalArgumentException("Order in status " + o.getStatus() + " cannot be dispatched");
        }
        for (OrderLine line : o.getLines()) {
            // sale: leave SELLABLE
            move(companyId, o.getStoreId(), line.getProductId(), line.getUomId(),
                    line.getQty().negate(), StockStatus.SELLABLE, "SALE", o.getId(), line.getId(), actorId);
            // clear the reservation
            if (line.getReservedQty() != null && line.getReservedQty().signum() > 0) {
                move(companyId, o.getStoreId(), line.getProductId(), line.getUomId(),
                        line.getReservedQty().negate(), StockStatus.RESERVED, "UNRESERVE",
                        o.getId(), line.getId(), actorId);
                line.setReservedQty(BigDecimal.ZERO);
            }
        }
        o.setStatus("DISPATCHED");
        o.setUpdatedBy(actorId);
        CustomerOrder saved = orders.save(o);

        // ensure a delivery record exists for the rider app
        if (deliveries.findByOrderId(saved.getId()).isEmpty()) {
            Delivery d = new Delivery();
            d.setCompanyId(companyId);
            d.setOrderId(saved.getId());
            d.setStatus("ASSIGNED");
            d.setAssignedAt(Instant.now());
            deliveries.save(d);
        }
        return saved;
    }

    @Transactional
    public Delivery assignRider(UUID companyId, UUID orderId, UUID riderId) {
        Delivery d = deliveries.findByOrderId(orderId).orElseGet(() -> {
            Delivery x = new Delivery();
            x.setCompanyId(companyId);
            x.setOrderId(orderId);
            return x;
        });
        d.setRiderId(riderId);
        d.setStatus("ASSIGNED");
        d.setAssignedAt(Instant.now());
        return deliveries.save(d);
    }

    private void move(UUID companyId, UUID storeId, UUID productId, UUID uomId, BigDecimal qty,
                      StockStatus status, String type, UUID orderId, UUID lineId, UUID actorId) {
        StockMovement m = new StockMovement();
        m.setCompanyId(companyId);
        m.setStoreId(storeId);
        m.setProductId(productId);
        m.setUomId(uomId);
        m.setQty(qty);
        m.setStockStatus(status);
        m.setMovementType(type);
        m.setSourceType("ORDER");
        m.setSourceId(orderId);
        m.setSourceLineId(lineId);
        m.setPostedBy(actorId);
        m.setCorrelationId(orderId);
        inventory.post(m);
    }

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
}
