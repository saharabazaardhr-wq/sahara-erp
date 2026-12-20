package in.saharabazaar.erp.lifecycle;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PromotionTransferRepository extends JpaRepository<PromotionTransfer, UUID> {
    Page<PromotionTransfer> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<PromotionTransfer> findByIdAndCompanyId(UUID id, UUID companyId);
}
