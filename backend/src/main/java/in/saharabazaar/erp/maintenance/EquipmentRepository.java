package in.saharabazaar.erp.maintenance;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EquipmentRepository extends JpaRepository<Equipment, UUID> {
    Optional<Equipment> findByIdAndCompanyId(UUID id, UUID companyId);
    boolean existsByCompanyIdAndCode(UUID companyId, String code);
    Page<Equipment> findByCompanyId(UUID companyId, Pageable pageable);
}
