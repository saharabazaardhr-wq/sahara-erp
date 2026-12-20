package in.saharabazaar.erp.payroll;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PayrollRunRepository extends JpaRepository<PayrollRun, UUID> {
    Page<PayrollRun> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<PayrollRun> findByIdAndCompanyId(UUID id, UUID companyId);
    boolean existsByCompanyIdAndPeriodCode(UUID companyId, String periodCode);
}
