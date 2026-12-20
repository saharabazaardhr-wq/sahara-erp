package in.saharabazaar.erp.recruitment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface JoiningRepository extends JpaRepository<Joining, UUID> {
    Page<Joining> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<Joining> findByIdAndCompanyId(UUID id, UUID companyId);
}
