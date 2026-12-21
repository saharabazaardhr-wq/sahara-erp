package in.saharabazaar.erp.store;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.util.UUID;

/** Branch / store (core.store) — read + create for Multi-Branch accounting. */
@Entity @Table(schema = "core", name = "store") @Getter @Setter
public class Store {
    @Id @Column(name = "id", updatable = false, nullable = false) private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "code", nullable = false) private String code;
    @Column(name = "name", nullable = false) private String name;
    @Column(name = "gstin") private String gstin;
    @Column(name = "phone") private String phone;
    @Column(name = "is_warehouse", nullable = false) private boolean warehouse = false;
}
