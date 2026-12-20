package in.saharabazaar.erp.lifecycle;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ContractorRepository extends JpaRepository<Contractor, UUID> {
    Page<Contractor> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<Contractor> findByIdAndCompanyId(UUID id, UUID companyId);
}
