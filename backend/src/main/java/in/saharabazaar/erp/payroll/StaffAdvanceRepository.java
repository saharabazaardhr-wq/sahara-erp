package in.saharabazaar.erp.payroll;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface StaffAdvanceRepository extends JpaRepository<StaffAdvance, UUID> {
    Page<StaffAdvance> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<StaffAdvance> findByIdAndCompanyId(UUID id, UUID companyId);

    long countByCompanyIdAndStatus(UUID companyId, String status);
}
