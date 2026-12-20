package in.saharabazaar.erp.orders;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface DeliveryRepository extends JpaRepository<Delivery, UUID> {

    Optional<Delivery> findByIdAndCompanyId(UUID id, UUID companyId);

    Optional<Delivery> findByOrderId(UUID orderId);

    @Query("""
            select d from Delivery d
            where d.companyId = :companyId
              and ( :riderId is null or d.riderId = :riderId )
              and ( :status is null or d.status = :status )
            """)
    Page<Delivery> search(@Param("companyId") UUID companyId,
                         @Param("riderId") UUID riderId,
                         @Param("status") String status,
                         Pageable pageable);
}
