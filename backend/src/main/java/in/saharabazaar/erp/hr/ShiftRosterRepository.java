package in.saharabazaar.erp.hr;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ShiftRosterRepository extends JpaRepository<ShiftRoster, UUID> {
    Page<ShiftRoster> findByCompanyId(UUID companyId, Pageable pageable);
}
