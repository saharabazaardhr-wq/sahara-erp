package in.saharabazaar.erp.ops;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface FloorTaskRepository extends JpaRepository<FloorTask, UUID> {

    Optional<FloorTask> findByIdAndCompanyId(UUID id, UUID companyId);

    @Query("""
            select t from FloorTask t
            where t.companyId = :companyId
              and ( :storeId is null or t.storeId = :storeId )
              and ( :status is null or t.status = :status )
              and ( :assignedTo is null or t.assignedTo = :assignedTo )
            """)
    Page<FloorTask> search(@Param("companyId") UUID companyId,
                          @Param("storeId") UUID storeId,
                          @Param("status") String status,
                          @Param("assignedTo") UUID assignedTo,
                          Pageable pageable);
}
