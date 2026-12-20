package in.saharabazaar.erp.compliance;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DisciplinaryCaseRepository extends JpaRepository<DisciplinaryCase, UUID> {
    Page<DisciplinaryCase> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<DisciplinaryCase> findByIdAndCompanyId(UUID id, UUID companyId);
}
