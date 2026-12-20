package in.saharabazaar.erp.hr;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Attendance record — maps to hr.attendance (V012). One row per employee per business date. */
@Entity
@Table(schema = "hr", name = "attendance")
@Getter
@Setter
public class Attendance {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "business_date", nullable = false)
    private LocalDate businessDate;

    @Column(name = "check_in")
    private Instant checkIn;

    @Column(name = "check_out")
    private Instant checkOut;

    @Column(name = "source", nullable = false)
    private String source = "DEVICE";

    // PRESENT, ABSENT, LATE, HALF_DAY, LEAVE, HOLIDAY, WEEKOFF
    @Column(name = "status", nullable = false)
    private String status = "PRESENT";

    @Column(name = "late_minutes")
    private Integer lateMinutes;

    @Column(name = "corrected_by")
    private UUID correctedBy;

    @Column(name = "correction_reason")
    private String correctionReason;

    @CreationTimestamp
    @Column(name = "latitude")
    private BigDecimal latitude;

    @Column(name = "longitude")
    private BigDecimal longitude;

    @Column(name = "geo_address")
    private String geoAddress;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;
}
