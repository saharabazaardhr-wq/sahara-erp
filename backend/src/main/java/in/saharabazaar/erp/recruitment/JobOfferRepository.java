package in.saharabazaar.erp.recruitment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface JobOfferRepository extends JpaRepository<JobOffer, UUID> {
    Page<JobOffer> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<JobOffer> findByIdAndCompanyId(UUID id, UUID companyId);
}
