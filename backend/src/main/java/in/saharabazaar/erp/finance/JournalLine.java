package in.saharabazaar.erp.finance;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.util.UUID;

/** Journal line — maps to fin.journal_line (V011). DB enforces exactly one of debit/credit > 0. */
@Entity
@Table(schema = "fin", name = "journal_line")
@Getter
@Setter
public class JournalLine {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "journal_id", nullable = false)
    private Journal journal;

    @Column(name = "line_no", nullable = false)
    private int lineNo;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "cost_center_id")
    private UUID costCenterId;

    @Column(name = "debit", nullable = false)
    private BigDecimal debit = BigDecimal.ZERO;

    @Column(name = "credit", nullable = false)
    private BigDecimal credit = BigDecimal.ZERO;

    @Column(name = "subledger")
    private String subledger;        // SALES, AP, AR, INVENTORY, TAX, CASH, BANK

    @Column(name = "party_type")
    private String partyType;        // SUPPLIER, CUSTOMER

    @Column(name = "party_id")
    private UUID partyId;

    @Column(name = "tax_code_id")
    private UUID taxCodeId;

    @Column(name = "narration")
    private String narration;
}
