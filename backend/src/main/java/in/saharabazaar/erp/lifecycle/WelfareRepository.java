package in.saharabazaar.erp.lifecycle;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WelfareRepository extends JpaRepository<Welfare, UUID> {
    Page<Welfare> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<Welfare> findByIdAndCompanyId(UUID id, UUID companyId);
}
