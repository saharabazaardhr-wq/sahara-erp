package in.saharabazaar.erp.finance.registers;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BudgetRepository extends JpaRepository<Budget, UUID> {
    List<Budget> findByCompanyId(UUID companyId);
    Optional<Budget> findByIdAndCompanyId(UUID id, UUID companyId);
}
