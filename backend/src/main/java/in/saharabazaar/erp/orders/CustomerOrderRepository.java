package in.saharabazaar.erp.orders;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, UUID> {

    Optional<CustomerOrder> findByIdAndCompanyId(UUID id, UUID companyId);

    @Query("""
            select o from CustomerOrder o
            where o.companyId = :companyId
              and ( :status is null or o.status = :status )
              and ( :customerId is null or o.customerId = :customerId )
            """)
    Page<CustomerOrder> search(@Param("companyId") UUID companyId,
                              @Param("status") String status,
                              @Param("customerId") UUID customerId,
                              Pageable pageable);

    @Query(value = "select core.next_document_no(:companyId, :storeId, 'ORD')", nativeQuery = true)
    String nextDocumentNo(@Param("companyId") UUID companyId, @Param("storeId") UUID storeId);
}
