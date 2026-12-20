package in.saharabazaar.erp.compliance;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PoshCaseRepository extends JpaRepository<PoshCase, UUID> {
    Page<PoshCase> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<PoshCase> findByIdAndCompanyId(UUID id, UUID companyId);
}
