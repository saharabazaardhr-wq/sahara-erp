package in.saharabazaar.erp.finance.registers;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity @Table(schema = "fin", name = "tds_entry") @Getter @Setter
public class TdsEntry {
    @Id @Column(name = "id", updatable = false, nullable = false) private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "party_name", nullable = false) private String partyName;
    @Column(name = "pan") private String pan;
    @Column(name = "section", nullable = false) private String section;
    @Column(name = "base_amount", nullable = false) private BigDecimal baseAmount = BigDecimal.ZERO;
    @Column(name = "tds_rate", nullable = false) private BigDecimal tdsRate = BigDecimal.ZERO;
    @Column(name = "tds_amount", nullable = false) private BigDecimal tdsAmount = BigDecimal.ZERO;
    @Column(name = "deducted_on") private LocalDate deductedOn;
    @Column(name = "deposited", nullable = false) private boolean deposited = false;
    @Column(name = "challan_no") private String challanNo;
}
