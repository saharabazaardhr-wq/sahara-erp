package in.saharabazaar.erp.pos;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SaleRepository extends JpaRepository<Sale, UUID> {

    Optional<Sale> findByIdAndCompanyId(UUID id, UUID companyId);

    // Idempotent replay guard (§11.1): a resynced offline bill returns the prior result.
    Optional<Sale> findByTransactionUuid(UUID transactionUuid);

    // Store-scoped invoice numbering via the DB function (V001).
    @Query(value = "select core.next_document_no(:companyId, :storeId, 'INV')", nativeQuery = true)
    String nextInvoiceNo(@Param("companyId") UUID companyId, @Param("storeId") UUID storeId);
}
