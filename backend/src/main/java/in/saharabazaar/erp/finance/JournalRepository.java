package in.saharabazaar.erp.finance;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface JournalRepository extends JpaRepository<Journal, UUID> {

    Optional<Journal> findByIdAndCompanyId(UUID id, UUID companyId);

    /** Idempotency guard: a source event posts at most one journal (F2 rule #4). */
    Optional<Journal> findByCompanyIdAndIdempotencyKey(UUID companyId, String idempotencyKey);

    Page<Journal> findByCompanyId(UUID companyId, Pageable pageable);

    @Query(value = "select core.next_document_no(:companyId, null, 'JV')", nativeQuery = true)
    String nextDocumentNo(@Param("companyId") UUID companyId);

    @Query("select j from Journal j where j.companyId = :c and j.status = 'POSTED' "
            + "and j.postingDate between :from and :to order by j.postingDate, j.documentNo")
    java.util.List<Journal> dayBook(@Param("c") UUID companyId,
                                    @Param("from") java.time.LocalDate from, @Param("to") java.time.LocalDate to);
}
