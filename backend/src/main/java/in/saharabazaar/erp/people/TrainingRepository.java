package in.saharabazaar.erp.people;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TrainingRepository extends JpaRepository<Training, UUID> {
    Page<Training> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<Training> findByIdAndCompanyId(UUID id, UUID companyId);
}
