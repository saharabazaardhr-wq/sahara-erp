package in.saharabazaar.erp.orders;

import in.saharabazaar.erp.common.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/** Rider-facing delivery operations (powers the Flutter delivery app, §4.17). */
@Service
public class DeliveryService {

    private final DeliveryRepository deliveries;
    private final CustomerOrderRepository orders;

    public DeliveryService(DeliveryRepository deliveries, CustomerOrderRepository orders) {
        this.deliveries = deliveries;
        this.orders = orders;
    }

    @Transactional(readOnly = true)
    public Page<Delivery> list(UUID companyId, UUID riderId, String status, Pageable p) {
        return deliveries.search(companyId, riderId, status, p);
    }

    @Transactional
    public Delivery updateStatus(UUID companyId, UUID id, String status, String proofUrl) {
        Delivery d = deliveries.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Delivery not found: " + id));
        Instant now = Instant.now();
        switch (status) {
            case "PICKED_UP" -> { d.setStatus("PICKED_UP"); d.setPickedUpAt(now); }
            case "EN_ROUTE"  -> d.setStatus("EN_ROUTE");
            case "DELIVERED" -> {
                d.setStatus("DELIVERED");
                d.setDeliveredAt(now);
                if (proofUrl != null) d.setProofUrl(proofUrl);
                orders.findByIdAndCompanyId(d.getOrderId(), companyId).ifPresent(o -> {
                    o.setStatus("DELIVERED");
                    orders.save(o);
                });
            }
            case "FAILED" -> d.setStatus("FAILED");
            default -> throw new IllegalArgumentException("Unknown delivery status: " + status);
        }
        return deliveries.save(d);
    }
}
