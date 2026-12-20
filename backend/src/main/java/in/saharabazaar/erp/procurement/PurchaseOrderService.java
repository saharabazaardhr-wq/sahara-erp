package in.saharabazaar.erp.procurement;

import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.procurement.dto.CreatePurchaseOrderRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class PurchaseOrderService {

    private final PurchaseOrderRepository repository;

    public PurchaseOrderService(PurchaseOrderRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Page<PurchaseOrder> list(UUID companyId, String status, UUID supplierId, Pageable pageable) {
        return repository.search(companyId, status, supplierId, pageable);
    }

    @Transactional(readOnly = true)
    public PurchaseOrder get(UUID companyId, UUID id) {
        return repository.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Purchase order not found: " + id));
    }

    @Transactional
    public PurchaseOrder create(UUID companyId, UUID actorId, CreatePurchaseOrderRequest req, String idempotencyKey) {
        if (req.deliveryStoreId() == null && req.deliveryWarehouseId() == null) {
            throw new IllegalArgumentException("A delivery store or warehouse is required");
        }
        PurchaseOrder po = new PurchaseOrder();
        po.setCompanyId(companyId);
        po.setDocumentNo(repository.nextDocumentNo(companyId));   // atomic allocation (DB fn)
        po.setSupplierId(req.supplierId());
        if (req.purchaseMode() != null) po.setPurchaseMode(req.purchaseMode());
        po.setDeliveryStoreId(req.deliveryStoreId());
        po.setDeliveryWarehouseId(req.deliveryWarehouseId());
        po.setExpectedDeliveryDate(req.expectedDeliveryDate());
        po.setFreightTotal(req.freightTotal() != null ? req.freightTotal() : BigDecimal.ZERO);
        po.setTerms(req.terms());
        po.setNotes(req.notes());
        po.setStatus("DRAFT");
        po.setIdempotencyKey(idempotencyKey);
        po.setCreatedBy(actorId);
        po.setUpdatedBy(actorId);

        int lineNo = 1;
        for (CreatePurchaseOrderRequest.Line l : req.lines()) {
            PurchaseOrderLine line = new PurchaseOrderLine();
            line.setLineNo(lineNo++);
            line.setProductId(l.productId());
            line.setUomId(l.uomId());
            line.setOrderedQty(l.quantity());
            line.setUnitRate(l.unitRate());
            line.setDiscountPercent(l.discountPercent() != null ? l.discountPercent() : BigDecimal.ZERO);
            line.setTaxCodeId(l.taxCodeId());
            line.setFreightAlloc(l.freightAlloc() != null ? l.freightAlloc() : BigDecimal.ZERO);
            line.setExpectedDeliveryDate(l.expectedDeliveryDate());
            po.addLine(line);
        }
        PurchaseOrder saved = repository.save(po);
        // reload so DB-computed line_total values are populated in the response
        return get(companyId, saved.getId());
    }

    private static final Set<String> APPROVABLE = Set.of("DRAFT", "SUBMITTED");

    @Transactional
    public PurchaseOrder approve(UUID companyId, UUID id, UUID actorId) {
        PurchaseOrder po = get(companyId, id);
        if (!APPROVABLE.contains(po.getStatus())) {
            throw new IllegalArgumentException("PO in status " + po.getStatus() + " cannot be approved");
        }
        po.setStatus("APPROVED");
        po.setApprovedBy(actorId);
        po.setApprovedAt(Instant.now());
        po.setUpdatedBy(actorId);
        return repository.save(po);
    }

    @Transactional
    public PurchaseOrder transition(UUID companyId, UUID id, String toStatus, UUID actorId) {
        PurchaseOrder po = get(companyId, id);
        List<String> allowed = List.of("DRAFT","SUBMITTED","APPROVED","SENT",
                "PARTIALLY_RECEIVED","RECEIVED","INVOICED","CLOSED","CANCELLED");
        if (!allowed.contains(toStatus)) {
            throw new IllegalArgumentException("Unknown PO status: " + toStatus);
        }
        po.setStatus(toStatus);
        po.setUpdatedBy(actorId);
        return repository.save(po);
    }
}
