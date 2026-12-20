package in.saharabazaar.erp.lifecycle;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AssetRepository extends JpaRepository<Asset, UUID> {
    Page<Asset> findByCompanyId(UUID companyId, Pageable pageable);
    Optional<Asset> findByIdAndCompanyId(UUID id, UUID companyId);
}
