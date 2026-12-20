package in.saharabazaar.erp.recruitment;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Offer — hr.job_offer (V018, Blueprint §4 #03). */
@Entity
@Table(schema = "hr", name = "job_offer")
@Getter
@Setter
public class JobOffer extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "candidate_id", nullable = false)
    private UUID candidateId;

    @Column(name = "designation")
    private String designation;

    @Column(name = "offered_ctc")
    private BigDecimal offeredCtc;

    @Column(name = "join_date")
    private LocalDate joinDate;

    // DRAFT, SENT, ACCEPTED, DECLINED
    @Column(name = "status", nullable = false)
    private String status = "DRAFT";
}
