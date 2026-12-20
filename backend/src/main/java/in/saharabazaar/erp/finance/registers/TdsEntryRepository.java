package in.saharabazaar.erp.finance.registers;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TdsEntryRepository extends JpaRepository<TdsEntry, UUID> {
    List<TdsEntry> findByCompanyId(UUID companyId);
    Optional<TdsEntry> findByIdAndCompanyId(UUID id, UUID companyId);
}
