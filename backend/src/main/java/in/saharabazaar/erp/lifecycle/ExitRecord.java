package in.saharabazaar.erp.lifecycle;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Exit + Full & Final — hr.exit_record (V023, Blueprint #23/#24). */
@Entity @Table(schema = "hr", name = "exit_record") @Getter @Setter
public class ExitRecord {
    @Id @UuidGenerator @Column(name = "id", updatable = false, nullable = false) private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "employee_id", nullable = false) private UUID employeeId;
    @Column(name = "resignation_date") private LocalDate resignationDate;
    @Column(name = "last_working_day") private LocalDate lastWorkingDay;
    @Column(name = "reason") private String reason;
    @Column(name = "notice_days") private Integer noticeDays;
    @Column(name = "leave_encashment", nullable = false) private BigDecimal leaveEncashment = BigDecimal.ZERO;
    @Column(name = "gratuity", nullable = false) private BigDecimal gratuity = BigDecimal.ZERO;
    @Column(name = "other_dues", nullable = false) private BigDecimal otherDues = BigDecimal.ZERO;
    @Column(name = "deductions", nullable = false) private BigDecimal deductions = BigDecimal.ZERO;
    @Column(name = "net_settlement", nullable = false) private BigDecimal netSettlement = BigDecimal.ZERO;
    @Column(name = "status", nullable = false) private String status = "INITIATED";
    @CreationTimestamp @Column(name = "created_at", updatable = false) private Instant createdAt;
}
