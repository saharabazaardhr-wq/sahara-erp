package in.saharabazaar.erp.finance.registers;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FixedAssetRepository extends JpaRepository<FixedAsset, UUID> {
    List<FixedAsset> findByCompanyId(UUID companyId);
    Optional<FixedAsset> findByIdAndCompanyId(UUID id, UUID companyId);
}
