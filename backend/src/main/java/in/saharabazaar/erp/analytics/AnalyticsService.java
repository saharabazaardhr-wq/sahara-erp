package in.saharabazaar.erp.analytics;

import in.saharabazaar.erp.common.NotFoundException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Read-only MIS/analytics over the rpt.* views (§4.18, §13), plus anomaly review.
 * Reporting is parameterised and company-scoped; views do the aggregation.
 */
@Service
public class AnalyticsService {

    private final JdbcTemplate jdbc;
    private final AnomalyEventRepository anomalies;

    public AnalyticsService(JdbcTemplate jdbc, AnomalyEventRepository anomalies) {
        this.jdbc = jdbc;
        this.anomalies = anomalies;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> dailySales(UUID companyId, UUID storeId, LocalDate from, LocalDate to) {
        return jdbc.queryForList("""
                select store_id, business_date, bills, gross, discount, tax, net
                from rpt.v_daily_sales
                where company_id = ?
                  and (?::uuid is null or store_id = ?::uuid)
                  and (?::date is null or business_date >= ?::date)
                  and (?::date is null or business_date <= ?::date)
                order by business_date desc
                """,
                companyId, asStr(storeId), asStr(storeId), asStr(from), asStr(from), asStr(to), asStr(to));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> categoryMargin(UUID companyId, LocalDate from, LocalDate to) {
        return jdbc.queryForList("""
                select category_id, category_name,
                       sum(revenue) revenue, sum(cost) cost, sum(margin) margin
                from rpt.v_category_margin
                where company_id = ?
                  and (?::date is null or business_date >= ?::date)
                  and (?::date is null or business_date <= ?::date)
                group by category_id, category_name
                order by margin desc
                """,
                companyId, asStr(from), asStr(from), asStr(to), asStr(to));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> supplierAgeing(UUID companyId) {
        return jdbc.queryForList(
                "select supplier_id, legal_name, outstanding, not_due, d0_30, d31_60, d60_plus "
                        + "from rpt.v_supplier_ageing where company_id = ? order by outstanding desc",
                companyId);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> nearExpiry(UUID companyId, UUID storeId) {
        return jdbc.queryForList("""
                select product_id, sku, name, batch_no, expiry_date, qty, horizon
                from rpt.v_near_expiry
                where company_id = ?
                  and (?::uuid is null or store_id = ?::uuid)
                order by expiry_date asc
                """,
                companyId, asStr(storeId), asStr(storeId));
    }

    // ---- anomalies ----
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<AnomalyEvent> anomalies(
            UUID companyId, String status, org.springframework.data.domain.Pageable p) {
        return anomalies.search(companyId, status, p);
    }

    @Transactional
    public AnomalyEvent review(UUID companyId, UUID id, String status, UUID actorId) {
        AnomalyEvent a = anomalies.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Anomaly not found: " + id));
        if (!List.of("OPEN", "REVIEWED", "DISMISSED", "ESCALATED").contains(status)) {
            throw new IllegalArgumentException("Unknown anomaly status: " + status);
        }
        a.setStatus(status);
        a.setReviewedBy(actorId);
        a.setReviewedAt(Instant.now());
        return anomalies.save(a);
    }

    private static String asStr(Object v) { return v == null ? null : v.toString(); }
}
