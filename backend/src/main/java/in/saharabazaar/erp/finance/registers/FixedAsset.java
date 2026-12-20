package in.saharabazaar.erp.finance.registers;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity @Table(schema = "fin", name = "fixed_asset") @Getter @Setter
public class FixedAsset {
    @Id @Column(name = "id", updatable = false, nullable = false) private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "code", nullable = false) private String code;
    @Column(name = "name", nullable = false) private String name;
    @Column(name = "category") private String category;
    @Column(name = "capitalized_on") private LocalDate capitalizedOn;
    @Column(name = "cost", nullable = false) private BigDecimal cost = BigDecimal.ZERO;
    @Column(name = "depreciation_method") private String depreciationMethod;
    @Column(name = "useful_life_months") private Integer usefulLifeMonths;
    @Column(name = "salvage_value", nullable = false) private BigDecimal salvageValue = BigDecimal.ZERO;
    @Column(name = "accumulated_depreciation", nullable = false) private BigDecimal accumulatedDepreciation = BigDecimal.ZERO;
    @Column(name = "status", nullable = false) private String status = "ACTIVE";
    @Column(name = "disposed_on") private LocalDate disposedOn;
    @Column(name = "disposal_value") private BigDecimal disposalValue;
}
