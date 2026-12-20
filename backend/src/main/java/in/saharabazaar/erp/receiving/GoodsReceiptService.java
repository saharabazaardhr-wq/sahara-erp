package in.saharabazaar.erp.receiving;

import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.inventory.InventoryService;
import in.saharabazaar.erp.inventory.StockStatus;
import in.saharabazaar.erp.receiving.dto.CreateGoodsReceiptRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
public class GoodsReceiptService {

    private final GoodsReceiptRepository repository;
    private final InventoryService inventory;

    public GoodsReceiptService(GoodsReceiptRepository repository, InventoryService inventory) {
        this.repository = repository;
        this.inventory = inventory;
    }

    @Transactional(readOnly = true)
    public Page<GoodsReceipt> list(UUID companyId, String status, UUID poId, Pageable pageable) {
        return repository.search(companyId, status, poId, pageable);
    }

    @Transactional(readOnly = true)
    public GoodsReceipt get(UUID companyId, UUID id) {
        return repository.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Goods receipt not found: " + id));
    }

    @Transactional
    public GoodsReceipt create(UUID companyId, UUID actorId, CreateGoodsReceiptRequest req, String idempotencyKey) {
        if (req.receiveStoreId() == null && req.receiveWarehouseId() == null) {
            throw new IllegalArgumentException("A receiving store or warehouse is required");
        }
        if (req.poId() == null && !req.blind()) {
            throw new IllegalArgumentException("A PO reference is required unless this is an approved blind receipt");
        }
        GoodsReceipt g = new GoodsReceipt();
        g.setCompanyId(companyId);
        g.setDocumentNo(repository.nextDocumentNo(companyId));
        g.setPoId(req.poId());
        g.setSupplierId(req.supplierId());
        g.setReceiveStoreId(req.receiveStoreId());
        g.setReceiveWarehouseId(req.receiveWarehouseId());
        g.setBlind(req.blind());
        g.setStatus("DRAFT");
        g.setIdempotencyKey(idempotencyKey);
        g.setNotes(req.notes());
        g.setCreatedBy(actorId);
        g.setUpdatedBy(actorId);

        int lineNo = 1;
        for (CreateGoodsReceiptRequest.Line l : req.lines()) {
            GoodsReceiptLine line = new GoodsReceiptLine();
            line.setLineNo(lineNo++);
            line.setPoLineId(l.poLineId());
            line.setProductId(l.productId());
            line.setUomId(l.uomId());
            line.setReceivedQty(nz(l.receivedQty()));
            line.setAcceptedQty(nz(l.acceptedQty()));
            line.setRejectedQty(nz(l.rejectedQty()));
            line.setShortQty(nz(l.shortQty()));
            line.setExcessQty(nz(l.excessQty()));
            line.setBatchNo(l.batchNo());
            line.setMfgDate(l.mfgDate());
            line.setExpiryDate(l.expiryDate());
            line.setReceivedTemp(l.receivedTemp());
            line.setUnitRate(l.unitRate());
            line.setRejectReason(l.rejectReason());
            g.addLine(line);
        }
        return repository.save(g);
    }

    /**
     * Post the GRN into stock (§4.5): accepted qty → SELLABLE, rejected → QUARANTINE.
     * Idempotent on status; a POSTED receipt is not posted again.
     */
    @Transactional
    public GoodsReceipt post(UUID companyId, UUID id, UUID actorId) {
        GoodsReceipt g = get(companyId, id);
        if ("POSTED".equals(g.getStatus())) {
            throw new IllegalArgumentException("Goods receipt already posted");
        }
        if ("CANCELLED".equals(g.getStatus())) {
            throw new IllegalArgumentException("Cancelled goods receipt cannot be posted");
        }
        for (GoodsReceiptLine l : g.getLines()) {
            if (l.getAcceptedQty() != null && l.getAcceptedQty().signum() > 0) {
                inventory.postReceipt(companyId, g.getReceiveStoreId(), g.getReceiveWarehouseId(), null,
                        l.getProductId(), l.getAcceptedQty(), l.getUomId(), l.getUnitRate(),
                        l.getBatchNo(), l.getExpiryDate(), StockStatus.SELLABLE,
                        g.getId(), l.getId(), actorId, g.getId());
            }
            if (l.getRejectedQty() != null && l.getRejectedQty().signum() > 0) {
                inventory.postReceipt(companyId, g.getReceiveStoreId(), g.getReceiveWarehouseId(), null,
                        l.getProductId(), l.getRejectedQty(), l.getUomId(), l.getUnitRate(),
                        l.getBatchNo(), l.getExpiryDate(), StockStatus.QUARANTINE,
                        g.getId(), l.getId(), actorId, g.getId());
            }
        }
        g.setStatus("POSTED");
        g.setPostedAt(Instant.now());
        g.setUpdatedBy(actorId);
        // NOTE: incrementing proc.purchase_order_line.received_qty and the 3-way
        // match are handled when the procurement module's receipt hook lands.
        return repository.save(g);
    }

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
}
