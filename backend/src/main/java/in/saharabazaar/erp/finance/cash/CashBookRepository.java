package in.saharabazaar.erp.finance.cash;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CashBookRepository extends JpaRepository<CashBook, UUID> {
    Optional<CashBook> findByIdAndCompanyId(UUID id, UUID companyId);
    List<CashBook> findByCompanyIdOrderByBranchIdAscCodeAsc(UUID companyId);
    List<CashBook> findByCompanyIdAndBranchId(UUID companyId, UUID branchId);
    boolean existsByCompanyIdAndCode(UUID companyId, String code);
}
