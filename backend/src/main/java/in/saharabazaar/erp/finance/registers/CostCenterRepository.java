package in.saharabazaar.erp.finance.registers;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CostCenterRepository extends JpaRepository<CostCenter, UUID> {
    List<CostCenter> findByCompanyId(UUID companyId);
    Optional<CostCenter> findByIdAndCompanyId(UUID id, UUID companyId);
}
