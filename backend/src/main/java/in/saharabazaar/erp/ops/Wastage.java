package in.saharabazaar.erp.ops;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Wastage / shrinkage header — maps to ops.wastage (V010, §4.13). No update/version columns. */
@Entity
@Table(schema = "ops", name = "wastage")
@Getter
@Setter
public class Wastage {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "store_id")
    private UUID storeId;

    @Column(name = "warehouse_id")
    private UUID warehouseId;

    @Column(name = "document_no", nullable = false)
    private String documentNo;

    @Column(name = "business_date", nullable = false)
    private LocalDate businessDate = LocalDate.now();

    // KNOWN_WASTAGE, UNEXPLAINED_SHRINKAGE
    @Column(name = "loss_class", nullable = false)
    private String lossClass;

    // DRAFT, APPROVED, POSTED, CANCELLED
    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @Column(name = "approved_by")
    private UUID approvedBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "created_by")
    private UUID createdBy;

    @OneToMany(mappedBy = "wastage", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WastageLine> lines = new ArrayList<>();

    public void addLine(WastageLine l) { l.setWastage(this); lines.add(l); }
}
