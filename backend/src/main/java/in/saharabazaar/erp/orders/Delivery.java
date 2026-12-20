package in.saharabazaar.erp.orders;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

/** Delivery assignment — maps to ord.delivery (V015, §4.17). */
@Entity
@Table(schema = "ord", name = "delivery")
@Getter
@Setter
public class Delivery {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "rider_id")
    private UUID riderId;

    // ASSIGNED, PICKED_UP, EN_ROUTE, DELIVERED, FAILED
    @Column(name = "status", nullable = false)
    private String status = "ASSIGNED";

    @Column(name = "assigned_at")
    private Instant assignedAt;

    @Column(name = "picked_up_at")
    private Instant pickedUpAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "proof_url")
    private String proofUrl;

    @Column(name = "notes")
    private String notes;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;

    @Version
    @Column(name = "version")
    private Integer version;
}
