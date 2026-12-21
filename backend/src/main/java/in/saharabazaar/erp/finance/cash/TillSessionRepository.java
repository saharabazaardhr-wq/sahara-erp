package in.saharabazaar.erp.finance.cash;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TillSessionRepository extends JpaRepository<TillSession, UUID> {
    Optional<TillSession> findByIdAndCompanyId(UUID id, UUID companyId);
    List<TillSession> findByCompanyIdAndBranchIdOrderByOpenedAtDesc(UUID companyId, UUID branchId);
    List<TillSession> findByCompanyIdAndStatusOrderByOpenedAtDesc(UUID companyId, String status);
}
