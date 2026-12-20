package in.saharabazaar.erp.finance.registers;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.util.UUID;

@Entity @Table(schema = "fin", name = "cost_center") @Getter @Setter
public class CostCenter {
    @Id @Column(name = "id", updatable = false, nullable = false) private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "code", nullable = false) private String code;
    @Column(name = "name", nullable = false) private String name;
    @Column(name = "store_id") private UUID storeId;
}
