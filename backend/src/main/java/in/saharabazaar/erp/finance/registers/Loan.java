package in.saharabazaar.erp.finance.registers;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity @Table(schema = "fin", name = "loan") @Getter @Setter
public class Loan {
    @Id @Column(name = "id", updatable = false, nullable = false) private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "lender", nullable = false) private String lender;
    @Column(name = "loan_type", nullable = false) private String loanType = "TERM";
    @Column(name = "account_no") private String accountNo;
    @Column(name = "principal", nullable = false) private BigDecimal principal = BigDecimal.ZERO;
    @Column(name = "interest_rate", nullable = false) private BigDecimal interestRate = BigDecimal.ZERO;
    @Column(name = "start_date") private LocalDate startDate;
    @Column(name = "tenure_months") private Integer tenureMonths;
    @Column(name = "emi", nullable = false) private BigDecimal emi = BigDecimal.ZERO;
    @Column(name = "outstanding", nullable = false) private BigDecimal outstanding = BigDecimal.ZERO;
    @Column(name = "status", nullable = false) private String status = "ACTIVE";
}
