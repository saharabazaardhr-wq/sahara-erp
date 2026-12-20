package in.saharabazaar.erp.payroll;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Statutory config — hr.statutory_config (V020). Effective-date based; never hardcoded. */
@Entity
@Table(schema = "hr", name = "statutory_config")
@Getter
@Setter
public class StatutoryConfig {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "pf_employee_pct", nullable = false)
    private BigDecimal pfEmployeePct;

    @Column(name = "pf_wage_ceiling", nullable = false)
    private BigDecimal pfWageCeiling;

    @Column(name = "esi_employee_pct", nullable = false)
    private BigDecimal esiEmployeePct;

    @Column(name = "esi_wage_ceiling", nullable = false)
    private BigDecimal esiWageCeiling;

    @Column(name = "professional_tax", nullable = false)
    private BigDecimal professionalTax;
}
