package in.saharabazaar.erp.recruitment;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

/** Joining & onboarding checklist — hr.joining (V018, Blueprint §4 #04). */
@Entity
@Table(schema = "hr", name = "joining")
@Getter
@Setter
public class Joining extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "candidate_id")
    private UUID candidateId;

    @Column(name = "employee_id")
    private UUID employeeId;

    @Column(name = "join_date")
    private LocalDate joinDate;

    // IN_PROGRESS, COMPLETED, CANCELLED
    @Column(name = "status", nullable = false)
    private String status = "IN_PROGRESS";

    @Column(name = "docs_verified", nullable = false)
    private boolean docsVerified = false;

    @Column(name = "id_card_issued", nullable = false)
    private boolean idCardIssued = false;

    @Column(name = "device_mapped", nullable = false)
    private boolean deviceMapped = false;

    @Column(name = "department_allocated", nullable = false)
    private boolean departmentAllocated = false;

    @Column(name = "training_assigned", nullable = false)
    private boolean trainingAssigned = false;
}
