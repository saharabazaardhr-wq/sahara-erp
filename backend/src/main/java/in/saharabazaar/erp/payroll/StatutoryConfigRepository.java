package in.saharabazaar.erp.payroll;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface StatutoryConfigRepository extends JpaRepository<StatutoryConfig, UUID> {
    Optional<StatutoryConfig> findFirstByCompanyIdOrderByEffectiveFromDesc(UUID companyId);
}
