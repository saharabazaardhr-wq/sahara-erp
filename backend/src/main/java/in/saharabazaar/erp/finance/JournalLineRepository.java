package in.saharabazaar.erp.finance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Read model for finance reports — posted journal lines, navigated via the parent Journal. */
public interface JournalLineRepository extends JpaRepository<JournalLine, UUID> {

    @Query("select l from JournalLine l where l.journal.companyId = :c and l.journal.status = 'POSTED' "
            + "and l.journal.postingDate <= :asOf")
    List<JournalLine> postedUpTo(@Param("c") UUID companyId, @Param("asOf") LocalDate asOf);

    @Query("select l from JournalLine l where l.journal.companyId = :c and l.journal.status = 'POSTED' "
            + "and l.journal.postingDate between :from and :to")
    List<JournalLine> postedBetween(@Param("c") UUID companyId,
                                    @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select l from JournalLine l where l.journal.companyId = :c and l.journal.status = 'POSTED' "
            + "and l.accountId = :acc and l.journal.postingDate between :from and :to "
            + "order by l.journal.postingDate, l.journal.documentNo, l.lineNo")
    List<JournalLine> ledger(@Param("c") UUID companyId, @Param("acc") UUID accountId,
                             @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select l from JournalLine l where l.journal.companyId = :c and l.journal.status = 'POSTED' "
            + "and l.accountId = :acc and l.journal.postingDate < :before")
    List<JournalLine> beforeForAccount(@Param("c") UUID companyId, @Param("acc") UUID accountId,
                                       @Param("before") LocalDate before);

    @Query("select l from JournalLine l where l.journal.companyId = :c and l.journal.status = 'POSTED' "
            + "and l.partyType = :pt and l.journal.postingDate <= :asOf")
    List<JournalLine> partyLines(@Param("c") UUID companyId, @Param("pt") String partyType,
                                 @Param("asOf") LocalDate asOf);
}
