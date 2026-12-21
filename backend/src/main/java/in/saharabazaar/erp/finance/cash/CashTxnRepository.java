package in.saharabazaar.erp.finance.cash;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CashTxnRepository extends JpaRepository<CashTxn, UUID> {

    Optional<CashTxn> findByIdAndCompanyId(UUID id, UUID companyId);

    List<CashTxn> findByCashBookIdAndTxnDateOrderByCreatedAtAsc(UUID cashBookId, LocalDate txnDate);

    List<CashTxn> findByCompanyIdAndBranchIdAndTxnDateBetweenOrderByTxnDateAscCreatedAtAsc(
            UUID companyId, UUID branchId, LocalDate from, LocalDate to);

    /** Signed running balance of a cash book up to and including a date (POSTED only). */
    @Query("select coalesce(sum(case when t.direction = 'IN' then t.amount else -t.amount end), 0) "
            + "from CashTxn t where t.cashBookId = :bookId and t.status = 'POSTED' and t.txnDate <= :date")
    BigDecimal balanceOn(@Param("bookId") UUID bookId, @Param("date") LocalDate date);

    /** Net cash movement of a cash book on a single date (POSTED only) — for daily closing. */
    @Query("select coalesce(sum(case when t.direction = 'IN' then t.amount else -t.amount end), 0) "
            + "from CashTxn t where t.cashBookId = :bookId and t.status = 'POSTED' and t.txnDate = :date")
    BigDecimal netOnDate(@Param("bookId") UUID bookId, @Param("date") LocalDate date);

    /** Cash collected against one till session (SALE IN) — basis for expected cash at close. */
    @Query("select coalesce(sum(t.amount), 0) from CashTxn t "
            + "where t.tillSessionId = :sessionId and t.status = 'POSTED' "
            + "and t.txnType = 'SALE' and t.direction = 'IN'")
    BigDecimal cashSalesForSession(@Param("sessionId") UUID sessionId);

    /** Net cash through a till session (IN minus OUT, POSTED) — sales in, payouts out. */
    @Query("select coalesce(sum(case when t.direction = 'IN' then t.amount else -t.amount end), 0) "
            + "from CashTxn t where t.tillSessionId = :sessionId and t.status = 'POSTED'")
    BigDecimal netForSession(@Param("sessionId") UUID sessionId);
}
