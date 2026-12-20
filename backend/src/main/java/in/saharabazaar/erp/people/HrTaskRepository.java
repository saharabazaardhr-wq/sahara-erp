package in.saharabazaar.erp.people;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface HrTaskRepository extends JpaRepository<HrTask, UUID> {
    Page<HrTask> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<HrTask> findByIdAndCompanyId(UUID id, UUID companyId);
}
