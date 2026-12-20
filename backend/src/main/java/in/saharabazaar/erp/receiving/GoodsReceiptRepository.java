package in.saharabazaar.erp.receiving;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface GoodsReceiptRepository extends JpaRepository<GoodsReceipt, UUID> {

    Optional<GoodsReceipt> findByIdAndCompanyId(UUID id, UUID companyId);

    @Query("""
            select g from GoodsReceipt g
            where g.companyId = :companyId
              and ( :status is null or g.status = :status )
              and ( :poId is null or g.poId = :poId )
            """)
    Page<GoodsReceipt> search(@Param("companyId") UUID companyId,
                             @Param("status") String status,
                             @Param("poId") UUID poId,
                             Pageable pageable);

    @Query(value = "select core.next_document_no(:companyId, null, 'GRN')", nativeQuery = true)
    String nextDocumentNo(@Param("companyId") UUID companyId);
}
