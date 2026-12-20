package in.saharabazaar.erp.finance.period;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.util.UUID;

@Entity @Table(schema = "fin", name = "period") @Getter @Setter
public class FinPeriod {
    @Id @Column(name = "id", updatable = false, nullable = false) private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "code", nullable = false) private String code;
    @Column(name = "start_date", nullable = false) private LocalDate startDate;
    @Column(name = "end_date", nullable = false) private LocalDate endDate;
    @Column(name = "status", nullable = false) private String status = "OPEN";
    @Column(name = "reopen_reason") private String reopenReason;
}
