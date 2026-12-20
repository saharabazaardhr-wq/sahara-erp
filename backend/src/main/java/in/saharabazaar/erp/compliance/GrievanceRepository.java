package in.saharabazaar.erp.compliance;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface GrievanceRepository extends JpaRepository<Grievance, UUID> {
    Page<Grievance> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<Grievance> findByIdAndCompanyId(UUID id, UUID companyId);
}
