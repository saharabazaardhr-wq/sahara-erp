package in.saharabazaar.erp.finance;

import in.saharabazaar.erp.common.MasterStatus;
import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.finance.dto.FinanceDtos.CreateAccountRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AccountService {

    private final AccountRepository repository;

    public AccountService(AccountRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Page<Account> list(UUID companyId, Pageable pageable) {
        return repository.findByCompanyId(companyId, pageable);
    }

    @Transactional(readOnly = true)
    public Account get(UUID companyId, UUID id) {
        return repository.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Account not found: " + id));
    }

    @Transactional
    public Account create(UUID companyId, UUID actorId, CreateAccountRequest req) {
        if (repository.existsByCompanyIdAndCode(companyId, req.code())) {
            throw new IllegalArgumentException("Account code already exists: " + req.code());
        }
        Account a = new Account();
        a.setCompanyId(companyId);
        a.setCode(req.code());
        a.setName(req.name());
        a.setAccountType(req.accountType());
        a.setParentId(req.parentId());
        if (req.postable() != null) a.setPostable(req.postable());
        if (req.currency() != null) a.setCurrency(req.currency());
        a.setStatus(MasterStatus.ACTIVE);
        a.setCreatedBy(actorId);
        a.setUpdatedBy(actorId);
        return repository.save(a);
    }
}
