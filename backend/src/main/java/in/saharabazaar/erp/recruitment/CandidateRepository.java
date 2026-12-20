package in.saharabazaar.erp.recruitment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CandidateRepository extends JpaRepository<Candidate, UUID> {
    Page<Candidate> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<Candidate> findByIdAndCompanyId(UUID id, UUID companyId);
}
