package in.saharabazaar.erp.people;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface KpiReviewRepository extends JpaRepository<KpiReview, UUID> {
    Page<KpiReview> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<KpiReview> findByIdAndCompanyId(UUID id, UUID companyId);
}
