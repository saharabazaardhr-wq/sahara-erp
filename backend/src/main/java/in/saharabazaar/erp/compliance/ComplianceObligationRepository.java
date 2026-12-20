package in.saharabazaar.erp.compliance;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ComplianceObligationRepository extends JpaRepository<ComplianceObligation, UUID> {
    Page<ComplianceObligation> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<ComplianceObligation> findByIdAndCompanyId(UUID id, UUID companyId);

    long countByCompanyIdAndStatus(UUID companyId, String status);
}
