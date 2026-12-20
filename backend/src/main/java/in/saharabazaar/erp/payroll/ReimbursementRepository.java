package in.saharabazaar.erp.payroll;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ReimbursementRepository extends JpaRepository<Reimbursement, UUID> {
    Page<Reimbursement> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<Reimbursement> findByIdAndCompanyId(UUID id, UUID companyId);
}
