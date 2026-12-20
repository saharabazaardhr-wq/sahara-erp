package in.saharabazaar.erp.procurement;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, UUID> {

    Optional<PurchaseOrder> findByIdAndCompanyId(UUID id, UUID companyId);

    @Query("""
            select po from PurchaseOrder po
            where po.companyId = :companyId
              and ( :status is null or po.status = :status )
              and ( :supplierId is null or po.supplierId = :supplierId )
            """)
    Page<PurchaseOrder> search(@Param("companyId") UUID companyId,
                              @Param("status") String status,
                              @Param("supplierId") UUID supplierId,
                              Pageable pageable);

    // Atomic document-number allocation using the DB function (migration V001).
    @Query(value = "select core.next_document_no(:companyId, null, 'PO')", nativeQuery = true)
    String nextDocumentNo(@Param("companyId") UUID companyId);
}
