package in.saharabazaar.erp.finance.cash;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.util.UUID;

/** Denomination count line captured at till close (fin.till_denomination). */
@Entity @Table(schema = "fin", name = "till_denomination") @Getter @Setter
public class TillDenomination {
    @Id @UuidGenerator @Column(name = "id", updatable = false, nullable = false) private UUID id;
    @Column(name = "till_session_id", nullable = false) private UUID tillSessionId;
    @Column(name = "denom", nullable = false) private BigDecimal denom;
    @Column(name = "qty", nullable = false) private Integer qty = 0;
    @Column(name = "line_amount", nullable = false) private BigDecimal lineAmount = BigDecimal.ZERO;
}
