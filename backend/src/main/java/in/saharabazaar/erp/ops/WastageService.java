package in.saharabazaar.erp.ops;

import in.saharabazaar.erp.catalogue.Product;
import in.saharabazaar.erp.catalogue.ProductRepository;
import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.inventory.InventoryService;
import in.saharabazaar.erp.inventory.StockMovement;
import in.saharabazaar.erp.inventory.StockStatus;
import in.saharabazaar.erp.ops.dto.OpsDtos.CreateWastageRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Service
public class WastageService {

    private final WastageRepository repository;
    private final InventoryService inventory;
    private final ProductRepository products;

    public WastageService(WastageRepository repository, InventoryService inventory,
                          ProductRepository products) {
        this.repository = repository;
        this.inventory = inventory;
        this.products = products;
    }

    @Transactional(readOnly = true)
    public Page<Wastage> list(UUID companyId, Pageable pageable) {
        return repository.findByCompanyId(companyId, pageable);
    }

    @Transactional(readOnly = true)
    public Wastage get(UUID companyId, UUID id) {
        return repository.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Wastage not found: " + id));
    }

    @Transactional
    public Wastage create(UUID companyId, UUID actorId, CreateWastageRequest req) {
        if (req.storeId() == null && req.warehouseId() == null) {
            throw new IllegalArgumentException("A store or warehouse is required");
        }
        Wastage w = new Wastage();
        w.setCompanyId(companyId);
        w.setStoreId(req.storeId());
        w.setWarehouseId(req.warehouseId());
        w.setDocumentNo(repository.nextDocumentNo(companyId, req.storeId()));
        w.setLossClass(req.lossClass());
        w.setStatus("DRAFT");
        w.setCreatedBy(actorId);
        for (CreateWastageRequest.Line l : req.lines()) {
            WastageLine line = new WastageLine();
            line.setProductId(l.productId());
            line.setLocationId(l.locationId());
            line.setBatchNo(l.batchNo());
            line.setQty(l.qty());
            line.setUnitCost(l.unitCost());
            if (l.unitCost() != null) line.setTotalCost(l.unitCost().multiply(l.qty()));
            line.setReasonCode(l.reasonCode());
            line.setEvidenceUrl(l.evidenceUrl());
            w.addLine(line);
        }
        return repository.save(w);
    }

    /** Approve + post: remove wasted qty from SELLABLE as a reason-coded WASTAGE movement (§4.13). */
    @Transactional
    public Wastage post(UUID companyId, UUID id, UUID actorId) {
        Wastage w = get(companyId, id);
        if ("POSTED".equals(w.getStatus())) {
            throw new IllegalArgumentException("Wastage already posted");
        }
        for (WastageLine l : w.getLines()) {
            Product product = products.findById(l.getProductId())
                    .orElseThrow(() -> new NotFoundException("Product not found: " + l.getProductId()));
            StockMovement m = new StockMovement();
            m.setCompanyId(companyId);
            m.setStoreId(w.getStoreId());
            m.setWarehouseId(w.getWarehouseId());
            m.setLocationId(l.getLocationId());
            m.setProductId(l.getProductId());
            m.setBatchNo(l.getBatchNo());
            m.setQty(l.getQty().negate());        // out of stock
            m.setUomId(product.getBaseUomId());   // movement uses the product's base UOM
            m.setUnitCost(l.getUnitCost());
            m.setStockStatus(StockStatus.SELLABLE);
            m.setMovementType("WASTAGE");
            m.setSourceType("WASTAGE");
            m.setSourceId(w.getId());
            m.setSourceLineId(l.getId());
            m.setReasonCode(l.getReasonCode());
            m.setBusinessDate(w.getBusinessDate() != null ? w.getBusinessDate() : LocalDate.now());
            m.setPostedBy(actorId);
            m.setCorrelationId(w.getId());
            inventory.post(m);
        }
        w.setStatus("POSTED");
        w.setApprovedBy(actorId);
        return repository.save(w);
    }
}
