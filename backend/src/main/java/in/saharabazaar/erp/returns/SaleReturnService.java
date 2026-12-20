package in.saharabazaar.erp.returns;

import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.inventory.InventoryService;
import in.saharabazaar.erp.inventory.StockMovement;
import in.saharabazaar.erp.inventory.StockStatus;
import in.saharabazaar.erp.returns.dto.SaleReturnDtos.CreateSaleReturnRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class SaleReturnService {

    private final SaleReturnRepository repository;
    private final InventoryService inventory;

    public SaleReturnService(SaleReturnRepository repository, InventoryService inventory) {
        this.repository = repository;
        this.inventory = inventory;
    }

    @Transactional(readOnly = true)
    public Page<SaleReturn> list(UUID companyId, Pageable pageable) {
        return repository.findByCompanyId(companyId, pageable);
    }

    @Transactional(readOnly = true)
    public SaleReturn get(UUID companyId, UUID id) {
        return repository.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Sale return not found: " + id));
    }

    @Transactional
    public SaleReturn create(UUID companyId, UUID actorId, CreateSaleReturnRequest req) {
        if (req.originalSaleId() == null && !req.exception()) {
            throw new IllegalArgumentException("Original invoice required unless an authorized exception (§4.9)");
        }
        SaleReturn r = new SaleReturn();
        r.setCompanyId(companyId);
        r.setStoreId(req.storeId());
        r.setDocumentNo(repository.nextDocumentNo(companyId, req.storeId()));
        r.setOriginalSaleId(req.originalSaleId());
        r.setException(req.exception());
        r.setReason(req.reason());
        r.setRefundTender(req.refundTender());
        r.setStatus("DRAFT");
        r.setCreatedBy(actorId);
        r.setUpdatedBy(actorId);

        BigDecimal refund = BigDecimal.ZERO;
        for (CreateSaleReturnRequest.Line l : req.lines()) {
            SaleReturnLine line = new SaleReturnLine();
            line.setOriginalLineId(l.originalLineId());
            line.setProductId(l.productId());
            line.setUomId(l.uomId());
            line.setQty(l.qty());
            line.setCondition(l.condition());
            line.setDisposition(l.disposition());
            line.setRefundAmount(nz(l.refundAmount()));
            line.setTaxAmount(nz(l.taxAmount()));
            r.addLine(line);
            refund = refund.add(nz(l.refundAmount()));
        }
        r.setRefundAmount(refund);
        return repository.save(r);
    }

    /**
     * Approve + process the refund and route stock by disposition (§4.9):
     * SELLABLE → back into sellable stock; QUARANTINE → quarantine; others no stock add.
     */
    @Transactional
    public SaleReturn process(UUID companyId, UUID id, UUID actorId) {
        SaleReturn r = get(companyId, id);
        if ("REFUNDED".equals(r.getStatus())) {
            throw new IllegalArgumentException("Return already processed");
        }
        for (SaleReturnLine l : r.getLines()) {
            StockStatus target = switch (l.getDisposition()) {
                case "SELLABLE" -> StockStatus.SELLABLE;
                case "QUARANTINE" -> StockStatus.QUARANTINE;
                default -> null;   // SUPPLIER_RETURN / WRITE_OFF / INSPECT → no stock add here
            };
            if (target != null && l.getQty() != null && l.getQty().signum() > 0) {
                StockMovement m = new StockMovement();
                m.setCompanyId(companyId);
                m.setStoreId(r.getStoreId());
                m.setProductId(l.getProductId());
                m.setQty(l.getQty());                 // positive = back into stock
                m.setUomId(l.getUomId());
                m.setStockStatus(target);
                m.setMovementType("SALE_RETURN");
                m.setSourceType("SALE_RETURN");
                m.setSourceId(r.getId());
                m.setSourceLineId(l.getId());
                m.setBusinessDate(r.getBusinessDate());
                m.setPostedBy(actorId);
                m.setCorrelationId(r.getId());
                inventory.post(m);
            }
        }
        r.setStatus("REFUNDED");
        r.setApprovedBy(actorId);
        r.setUpdatedBy(actorId);
        return repository.save(r);
    }

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
}
