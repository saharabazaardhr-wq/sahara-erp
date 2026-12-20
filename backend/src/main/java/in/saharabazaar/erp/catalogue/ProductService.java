package in.saharabazaar.erp.catalogue;

import in.saharabazaar.erp.catalogue.dto.CreateProductRequest;
import in.saharabazaar.erp.common.MasterStatus;
import in.saharabazaar.erp.common.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Business logic for products. Company scope is supplied by the caller (from the token). */
@Service
public class ProductService {

    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Page<Product> list(UUID companyId, String query, Pageable pageable) {
        return repository.search(companyId, query, pageable);
    }

    @Transactional(readOnly = true)
    public Product get(UUID companyId, UUID id) {
        return repository.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Product not found: " + id));
    }

    @Transactional
    public Product create(UUID companyId, UUID actorId, CreateProductRequest req) {
        if (repository.existsByCompanyIdAndSku(companyId, req.sku())) {
            throw new IllegalArgumentException("SKU already exists: " + req.sku());
        }
        Product p = new Product();
        p.setCompanyId(companyId);
        p.setSku(req.sku());
        p.setName(req.name());
        p.setShortDesc(req.shortDesc());
        p.setBrandId(req.brandId());
        p.setCategoryId(req.categoryId());
        p.setHsnSac(req.hsnSac());
        p.setTaxCodeId(req.taxCodeId());
        p.setBaseUomId(req.baseUomId());
        p.setMrp(req.mrp());
        p.setSellingPrice(req.sellingPrice());
        if (req.costMethod() != null) p.setCostMethod(req.costMethod());
        p.setFoodFlag(req.foodFlag());
        p.setWeighed(req.weighed());
        p.setBatchTracked(req.batchTracked());
        p.setExpiryTracked(req.expiryTracked());
        p.setStatus(MasterStatus.ACTIVE);
        p.setCreatedBy(actorId);
        p.setUpdatedBy(actorId);
        return repository.save(p);
    }

    /**
     * Soft-deactivate (Blueprint §4.1: never hard-delete a SKU with history;
     * use inactive/discontinued status instead).
     */
    @Transactional
    public Product deactivate(UUID companyId, UUID id, UUID actorId) {
        Product p = get(companyId, id);
        p.setStatus(MasterStatus.DISCONTINUED);
        p.setUpdatedBy(actorId);
        return repository.save(p);
    }
}
