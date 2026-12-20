package in.saharabazaar.erp.hr;

import in.saharabazaar.erp.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

/** Employee master — maps to hr.employee (V012, §4.15). Access restricted to HR roles. */
@Entity
@Table(schema = "hr", name = "employee")
@Getter
@Setter
public class Employee extends BaseEntity {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "emp_code", nullable = false)
    private String empCode;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "app_user_id")
    private UUID appUserId;

    @Column(name = "store_id")
    private UUID storeId;

    @Column(name = "department_id")
    private UUID departmentId;

    @Column(name = "designation")
    private String designation;

    // ACTIVE, ON_LEAVE, SUSPENDED, EXITED
    @Column(name = "employment_status", nullable = false)
    private String employmentStatus = "ACTIVE";

    @Column(name = "date_of_joining")
    private LocalDate dateOfJoining;

    @Column(name = "date_of_exit")
    private LocalDate dateOfExit;

    @Column(name = "phone")
    private String phone;

    // ---- Personal (Blueprint §3.A) ----
    @Column(name = "father_husband_name")
    private String fatherHusbandName;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "gender")
    private String gender;

    @Column(name = "email")
    private String email;

    @Column(name = "current_address")
    private String currentAddress;

    @Column(name = "permanent_address")
    private String permanentAddress;

    @Column(name = "photo_url")
    private String photoUrl;

    @Column(name = "id_verification_status")
    private String idVerificationStatus = "PENDING";

    // ---- Employment (Blueprint §3.B) ----
    @Column(name = "reporting_manager_id")
    private UUID reportingManagerId;

    @Column(name = "employment_type")
    private String employmentType;

    @Column(name = "probation_months")
    private Integer probationMonths;

    @Column(name = "confirmation_date")
    private LocalDate confirmationDate;

    @Column(name = "grade_band")
    private String gradeBand;

    @Column(name = "notice_period_days")
    private Integer noticePeriodDays;

    @Column(name = "weekly_off")
    private String weeklyOff;

    // ---- Bank & statutory (Blueprint §3.C) ----
    @Column(name = "bank_account_no")
    private String bankAccountNo;

    @Column(name = "bank_ifsc")
    private String bankIfsc;

    @Column(name = "bank_name")
    private String bankName;

    @Column(name = "pan")
    private String pan;

    @Column(name = "uan")
    private String uan;

    @Column(name = "esic_ip_no")
    private String esicIpNo;

    @Column(name = "pf_applicable", nullable = false)
    private boolean pfApplicable = false;

    @Column(name = "esi_applicable", nullable = false)
    private boolean esiApplicable = false;

    @Column(name = "nominee_name")
    private String nomineeName;

    @Column(name = "nominee_relation")
    private String nomineeRelation;
}
