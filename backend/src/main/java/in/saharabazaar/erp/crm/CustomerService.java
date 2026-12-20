package in.saharabazaar.erp.crm;

import in.saharabazaar.erp.common.MasterStatus;
import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.crm.dto.CustomerDtos.CreateCustomerRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class CustomerService {

    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Page<Customer> list(UUID companyId, String q, Pageable pageable) {
        return repository.search(companyId, q, pageable);
    }

    @Transactional(readOnly = true)
    public Customer get(UUID companyId, UUID id) {
        return repository.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Customer not found: " + id));
    }

    @Transactional
    public Customer create(UUID companyId, UUID actorId, CreateCustomerRequest req) {
        // Reuse an existing profile for the same mobile (avoid duplicates).
        var existing = repository.findByCompanyIdAndMobile(companyId, req.mobile());
        if (existing.isPresent()) return existing.get();

        Customer c = new Customer();
        c.setCompanyId(companyId);
        c.setMobile(req.mobile());
        c.setEmail(req.email());
        c.setName(req.name());
        c.setSegmentCode(req.segmentCode());
        if (req.consentGiven()) {
            c.setConsentAt(Instant.now());
            c.setConsentSource(req.consentSource());
        }
        c.setStatus(MasterStatus.ACTIVE);
        c.setCreatedBy(actorId);
        c.setUpdatedBy(actorId);
        return repository.save(c);
    }
}
