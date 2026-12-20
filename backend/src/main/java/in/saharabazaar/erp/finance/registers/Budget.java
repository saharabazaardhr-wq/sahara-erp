package in.saharabazaar.erp.finance.registers;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.util.UUID;

@Entity @Table(schema = "fin", name = "budget") @Getter @Setter
public class Budget {
    @Id @Column(name = "id", updatable = false, nullable = false) private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "account_id", nullable = false) private UUID accountId;
    @Column(name = "period_code", nullable = false) private String periodCode;
    @Column(name = "amount", nullable = false) private BigDecimal amount = BigDecimal.ZERO;
    @Column(name = "note") private String note;
}
