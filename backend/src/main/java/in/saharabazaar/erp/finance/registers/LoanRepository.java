package in.saharabazaar.erp.finance.registers;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LoanRepository extends JpaRepository<Loan, UUID> {
    List<Loan> findByCompanyId(UUID companyId);
    Optional<Loan> findByIdAndCompanyId(UUID id, UUID companyId);
}
