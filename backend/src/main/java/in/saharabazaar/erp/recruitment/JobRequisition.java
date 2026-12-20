package in.saharabazaar.erp.recruitment;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/** Manpower requisition — hr.job_requisition (V018, Blueprint §4 #03). */
@Entity
@Table(schema = "hr", name = "job_requisition")
@Getter
@Setter
public class JobRequisition extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "store_id")
    private UUID storeId;

    @Column(name = "department")
    private String department;

    @Column(name = "designation", nullable = false)
    private String designation;

    @Column(name = "headcount", nullable = false)
    private Integer headcount = 1;

    @Column(name = "justification")
    private String justification;

    // REQUESTED, APPROVED, REJECTED, CLOSED
    @Column(name = "status", nullable = false)
    private String status = "REQUESTED";

    @Column(name = "approved_by")
    private UUID approvedBy;
}
