package in.saharabazaar.erp.finance.period;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FinPeriodRepository extends JpaRepository<FinPeriod, UUID> {
    List<FinPeriod> findByCompanyIdOrderByStartDateDesc(UUID companyId);
    Optional<FinPeriod> findByIdAndCompanyId(UUID id, UUID companyId);
    @Query("select p from FinPeriod p where p.companyId = :c and :d between p.startDate and p.endDate order by p.startDate desc")
    List<FinPeriod> findCovering(@Param("c") UUID companyId, @Param("d") LocalDate date);
}
