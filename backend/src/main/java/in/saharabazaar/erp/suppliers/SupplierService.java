package in.saharabazaar.erp.suppliers;

import in.saharabazaar.erp.common.MasterStatus;
import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.suppliers.dto.CreateSupplierRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class SupplierService {

    private final SupplierRepository repository;

    public SupplierService(SupplierRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Page<Supplier> list(UUID companyId, String query, Pageable pageable) {
        return repository.search(companyId, query, pageable);
    }

    @Transactional(readOnly = true)
    public Supplier get(UUID companyId, UUID id) {
        return repository.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Supplier not found: " + id));
    }

    @Transactional
    public Supplier create(UUID companyId, UUID actorId, CreateSupplierRequest req) {
        if (repository.existsByCompanyIdAndCode(companyId, req.code())) {
            throw new IllegalArgumentException("Supplier code already exists: " + req.code());
        }
        if (req.gstin() != null && !req.gstin().isBlank()
                && repository.existsByCompanyIdAndGstin(companyId, req.gstin())) {
            throw new IllegalArgumentException("A supplier with this GSTIN already exists: " + req.gstin());
        }
        Supplier s = new Supplier();
        s.setCompanyId(companyId);
        s.setCode(req.code());
        s.setLegalName(req.legalName());
        s.setTradeName(req.tradeName());
        s.setGstin(req.gstin());
        s.setPan(req.pan());
        s.setPaymentTerms(req.paymentTerms());
        if (req.creditDays() != null) s.setCreditDays(req.creditDays());
        if (req.creditLimit() != null) s.setCreditLimit(req.creditLimit()); else s.setCreditLimit(BigDecimal.ZERO);
        s.setBankName(req.bankName());
        s.setBankAccount(req.bankAccount());
        s.setBankIfsc(req.bankIfsc());
        s.setOnboardingStatus("DRAFT");
        s.setStatus(MasterStatus.ACTIVE);
        s.setCreatedBy(actorId);
        s.setUpdatedBy(actorId);
        return repository.save(s);
    }

    /** Onboarding transition (DRAFT→PENDING_APPROVAL→APPROVED / HOLD / BLOCKED), Blueprint §4.3. */
    @Transactional
    public Supplier setOnboardingStatus(UUID companyId, UUID id, String onboardingStatus, UUID actorId) {
        Supplier s = get(companyId, id);
        s.setOnboardingStatus(onboardingStatus);
        if ("BLOCKED".equals(onboardingStatus)) s.setStatus(MasterStatus.BLOCKED);
        s.setUpdatedBy(actorId);
        return repository.save(s);
    }

    @Transactional
    public Supplier deactivate(UUID companyId, UUID id, UUID actorId) {
        Supplier s = get(companyId, id);
        s.setStatus(MasterStatus.INACTIVE);
        s.setUpdatedBy(actorId);
        return repository.save(s);
    }
}
