package in.saharabazaar.erp.lifecycle;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ExitRecordRepository extends JpaRepository<ExitRecord, UUID> {
    Page<ExitRecord> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<ExitRecord> findByIdAndCompanyId(UUID id, UUID companyId);
}
