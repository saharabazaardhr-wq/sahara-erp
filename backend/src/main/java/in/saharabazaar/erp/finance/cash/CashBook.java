package in.saharabazaar.erp.finance.cash;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

/** Cash book master (fin.cash_book) — one per branch per type (MAIN/PETTY/TILL), mapped to a GL cash ledger. */
@Entity @Table(schema = "fin", name = "cash_book") @Getter @Setter
public class CashBook extends BaseEntity {
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "branch_id", nullable = false) private UUID branchId;
    @Column(name = "code", nullable = false) private String code;
    @Column(name = "name", nullable = false) private String name;
    @Column(name = "book_type", nullable = false) private String bookType; // MAIN, PETTY, TILL
    @Column(name = "gl_account_id", nullable = false) private UUID glAccountId;
    @Column(name = "imprest_limit") private BigDecimal imprestLimit;        // PETTY only
    @Column(name = "active", nullable = false) private boolean active = true;
}
