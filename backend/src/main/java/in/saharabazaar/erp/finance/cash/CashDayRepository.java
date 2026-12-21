package in.saharabazaar.erp.finance.cash;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface CashDayRepository extends JpaRepository<CashDay, UUID> {
    Optional<CashDay> findByCashBookIdAndBookDate(UUID cashBookId, LocalDate bookDate);
    Optional<CashDay> findTopByCashBookIdAndBookDateLessThanOrderByBookDateDesc(UUID cashBookId, LocalDate bookDate);
}
