package in.saharabazaar.erp.hr;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.util.UUID;

/** Leave balance — maps to hr.leave_balance (V019, Blueprint §7). */
@Entity
@Table(schema = "hr", name = "leave_balance")
@Getter
@Setter
public class LeaveBalance {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "leave_type", nullable = false)
    private String leaveType;

    @Column(name = "year", nullable = false)
    private Integer year;

    @Column(name = "entitled", nullable = false)
    private BigDecimal entitled = BigDecimal.ZERO;

    @Column(name = "used", nullable = false)
    private BigDecimal used = BigDecimal.ZERO;
}
