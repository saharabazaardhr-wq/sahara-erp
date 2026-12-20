package in.saharabazaar.erp.maintenance;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

/** Equipment asset — maps to mnt.equipment (V013, §4.16). */
@Entity
@Table(schema = "mnt", name = "equipment")
@Getter
@Setter
public class Equipment extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "store_id")
    private UUID storeId;

    @Column(name = "code", nullable = false)
    private String code;

    @Column(name = "name", nullable = false)
    private String name;

    // POS, SCANNER, PRINTER, FREEZER, REFRIGERATOR, AC, WEIGHING_SCALE, UPS, CCTV, OTHER
    @Column(name = "equip_type", nullable = false)
    private String equipType;

    @Column(name = "location_id")
    private UUID locationId;

    @Column(name = "serial_no")
    private String serialNo;

    @Column(name = "purchase_date")
    private LocalDate purchaseDate;

    @Column(name = "warranty_until")
    private LocalDate warrantyUntil;

    @Column(name = "fixed_asset_id")
    private UUID fixedAssetId;

    // OPERATIONAL, UNDER_MAINTENANCE, BREAKDOWN, RETIRED
    @Column(name = "status", nullable = false)
    private String status = "OPERATIONAL";
}
