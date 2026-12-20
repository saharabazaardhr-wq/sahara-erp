package in.saharabazaar.erp.payroll;

import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.hr.AttendanceRepository;
import in.saharabazaar.erp.payroll.PayrollDtos.CreateRunRequest;
import in.saharabazaar.erp.payroll.PayrollDtos.UpsertSalaryStructureRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

/** Payroll processing + statutory calculation (Blueprint §8–9). */
@Service
public class PayrollService {

    private final SalaryStructureRepository structures;
    private final PayrollRunRepository runs;
    private final PayrollLineRepository lines;
    private final StatutoryConfigRepository statutory;
    private final AttendanceRepository attendance;

    public PayrollService(SalaryStructureRepository structures, PayrollRunRepository runs,
                          PayrollLineRepository lines, StatutoryConfigRepository statutory,
                          AttendanceRepository attendance) {
        this.structures = structures;
        this.runs = runs;
        this.lines = lines;
        this.statutory = statutory;
        this.attendance = attendance;
    }

    private static BigDecimal nz(BigDecimal v) { return v != null ? v : BigDecimal.ZERO; }
    private static BigDecimal pct(BigDecimal base, BigDecimal percent) {
        return base.multiply(percent).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    // ---- Salary structures ----
    @Transactional(readOnly = true)
    public List<SalaryStructure> listStructures(UUID companyId) {
        return structures.findByCompanyId(companyId);
    }

    @Transactional
    public SalaryStructure upsertStructure(UUID companyId, UpsertSalaryStructureRequest req) {
        SalaryStructure s = structures.findByCompanyIdAndEmployeeId(companyId, req.employeeId())
                .orElseGet(() -> {
                    SalaryStructure x = new SalaryStructure();
                    x.setCompanyId(companyId);
                    x.setEmployeeId(req.employeeId());
                    return x;
                });
        s.setBasic(nz(req.basic()));
        s.setHra(nz(req.hra()));
        s.setDa(nz(req.da()));
        s.setConveyance(nz(req.conveyance()));
        s.setSpecialAllowance(nz(req.specialAllowance()));
        s.setOtherAllowance(nz(req.otherAllowance()));
        s.setEffectiveFrom(req.effectiveFrom());
        return structures.save(s);
    }

    // ---- Statutory ----
    @Transactional(readOnly = true)
    public StatutoryConfig statutory(UUID companyId) {
        return statutory.findFirstByCompanyIdOrderByEffectiveFromDesc(companyId)
                .orElseThrow(() -> new NotFoundException("No statutory config for company"));
    }

    // ---- Runs ----
    @Transactional(readOnly = true)
    public Page<PayrollRun> listRuns(UUID companyId, Pageable p) {
        return runs.findByCompanyId(companyId, p);
    }

    @Transactional
    public PayrollRun createRun(UUID companyId, UUID actorId, CreateRunRequest req) {
        if (runs.existsByCompanyIdAndPeriodCode(companyId, req.periodCode())) {
            throw new IllegalArgumentException("Payroll run already exists for period: " + req.periodCode());
        }
        PayrollRun r = new PayrollRun();
        r.setCompanyId(companyId);
        r.setPeriodCode(req.periodCode());
        r.setStatus("DRAFT");
        r.setCreatedBy(actorId);
        r.setUpdatedBy(actorId);
        return runs.save(r);
    }

    @Transactional
    public PayrollRun calculate(UUID companyId, UUID runId, UUID actorId) {
        PayrollRun run = runs.findByIdAndCompanyId(runId, companyId)
                .orElseThrow(() -> new NotFoundException("Run not found: " + runId));
        StatutoryConfig cfg = statutory(companyId);
        lines.deleteByPayrollRunId(runId);

        // Attendance window for this run's period ("YYYY-MM"). If the code can't be
        // parsed, proration is skipped (full pay).
        LocalDate monthFrom = null, monthTo = null;
        int monthDays = 0;
        try {
            YearMonth ym = YearMonth.parse(run.getPeriodCode().trim().substring(0, 7));
            monthFrom = ym.atDay(1); monthTo = ym.atEndOfMonth(); monthDays = ym.lengthOfMonth();
        } catch (Exception ignore) { /* no proration */ }

        for (SalaryStructure s : structures.findByCompanyId(companyId)) {
            BigDecimal fullBasic = nz(s.getBasic());
            BigDecimal fullGross = fullBasic.add(nz(s.getHra())).add(nz(s.getDa())).add(nz(s.getConveyance()))
                    .add(nz(s.getSpecialAllowance())).add(nz(s.getOtherAllowance()));

            // Prorate by attendance: present days / days in month.
            // Safety: if attendance is not maintained for this employee this month
            // (0 present records), pay the FULL salary instead of zero.
            long present = 0;
            BigDecimal payFactor = BigDecimal.ONE;
            BigDecimal paidDays = monthDays > 0 ? BigDecimal.valueOf(monthDays) : BigDecimal.ZERO;
            if (monthFrom != null) {
                present = attendance.countByCompanyIdAndEmployeeIdAndBusinessDateBetweenAndStatus(
                        companyId, s.getEmployeeId(), monthFrom, monthTo, "PRESENT");
                if (present > 0) {
                    payFactor = BigDecimal.valueOf(present)
                            .divide(BigDecimal.valueOf(monthDays), 6, RoundingMode.HALF_UP);
                    paidDays = BigDecimal.valueOf(present);
                }
            }

            BigDecimal basic = fullBasic.multiply(payFactor);
            BigDecimal gross = fullGross.multiply(payFactor);
            BigDecimal allowances = gross.subtract(basic);

            BigDecimal pfBase = basic.min(cfg.getPfWageCeiling());
            BigDecimal pf = pct(pfBase, cfg.getPfEmployeePct());
            BigDecimal esi = gross.compareTo(cfg.getEsiWageCeiling()) <= 0 ? pct(gross, cfg.getEsiEmployeePct()) : BigDecimal.ZERO;
            BigDecimal pt = nz(cfg.getProfessionalTax());
            BigDecimal advance = BigDecimal.ZERO;
            BigDecimal deductions = pf.add(esi).add(pt).add(advance);
            BigDecimal net = gross.subtract(deductions);

            PayrollLine line = new PayrollLine();
            line.setPayrollRunId(runId);
            line.setEmployeeId(s.getEmployeeId());
            line.setBasic(basic.setScale(2, RoundingMode.HALF_UP));
            line.setAllowances(allowances.setScale(2, RoundingMode.HALF_UP));
            line.setGrossEarnings(gross.setScale(2, RoundingMode.HALF_UP));
            line.setPf(pf);
            line.setEsi(esi);
            line.setProfessionalTax(pt);
            line.setAdvanceRecovery(advance);
            line.setDeductions(deductions.setScale(2, RoundingMode.HALF_UP));
            line.setNetPay(net.setScale(2, RoundingMode.HALF_UP));
            line.setPresentDays(BigDecimal.valueOf(present));
            line.setPaidDays(paidDays);
            line.setMonthDays(BigDecimal.valueOf(monthDays));
            lines.save(line);
        }
        run.setStatus("CALCULATED");
        run.setUpdatedBy(actorId);
        return runs.save(run);
    }

    @Transactional(readOnly = true)
    public List<PayrollLine> runLines(UUID companyId, UUID runId) {
        runs.findByIdAndCompanyId(runId, companyId)
                .orElseThrow(() -> new NotFoundException("Run not found: " + runId));
        return lines.findByPayrollRunId(runId);
    }

    @Transactional
    public PayrollRun setStatus(UUID companyId, UUID runId, UUID actorId, String status) {
        PayrollRun run = runs.findByIdAndCompanyId(runId, companyId)
                .orElseThrow(() -> new NotFoundException("Run not found: " + runId));
        run.setStatus(status);
        run.setUpdatedBy(actorId);
        return runs.save(run);
    }
}
