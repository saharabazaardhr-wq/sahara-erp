package in.saharabazaar.erp.recruitment;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/** Candidate pipeline — hr.candidate (V018, Blueprint §4 #03). */
@Entity
@Table(schema = "hr", name = "candidate")
@Getter
@Setter
public class Candidate extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "requisition_id")
    private UUID requisitionId;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "phone")
    private String phone;

    @Column(name = "email")
    private String email;

    @Column(name = "applied_designation")
    private String appliedDesignation;

    @Column(name = "source")
    private String source;

    @Column(name = "resume_url")
    private String resumeUrl;

    // APPLIED, SHORTLISTED, INTERVIEWED, SELECTED, REJECTED, OFFERED, JOINED
    @Column(name = "status", nullable = false)
    private String status = "APPLIED";

    @Column(name = "interview_notes")
    private String interviewNotes;
}
