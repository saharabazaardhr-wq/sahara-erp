package in.saharabazaar.erp.hr;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OvertimeRepository extends JpaRepository<Overtime, UUID> {
    Page<Overtime> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<Overtime> findByIdAndCompanyId(UUID id, UUID companyId);
}
