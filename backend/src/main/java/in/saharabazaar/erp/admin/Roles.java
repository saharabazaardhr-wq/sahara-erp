package in.saharabazaar.erp.admin;

import java.util.Map;

/** Role → scope-bundle mapping (Blueprint §26 RBAC). */
public final class Roles {
    private Roles() {}

    public static final String ALL =
        "catalogue.read catalogue.write crm.read crm.write deliveries.read deliveries.update "
      + "finance.post finance.read finance.write hr.attendance hr.read hr.write inventory.read "
      + "maintenance.read maintenance.write ops.approve ops.read ops.write orders.fulfil orders.read "
      + "orders.write pos.read pos.sell pricing.approve pricing.read pricing.write procurement.approve "
      + "procurement.read procurement.write receiving.post receiving.read receiving.write reports.read "
      + "reports.review returns.approve returns.read returns.write suppliers.approve suppliers.read "
      + "suppliers.write posh.access admin.manage";

    public static final Map<String, String> BUNDLES = Map.ofEntries(
        Map.entry("OWNER", ALL),
        Map.entry("HR_MANAGER", "hr.read hr.write hr.attendance reports.read reports.review"),
        Map.entry("HR_EXECUTIVE", "hr.read hr.write hr.attendance"),
        Map.entry("PAYROLL_MANAGER", "hr.read hr.write finance.read reports.read"),
        Map.entry("ACCOUNTS", "finance.read finance.write finance.post reports.read"),
        Map.entry("STORE_MANAGER", "catalogue.read inventory.read pos.read pos.sell orders.read orders.write orders.fulfil returns.read returns.write reports.read"),
        Map.entry("CASHIER", "pos.read pos.sell"),
        Map.entry("POSH_COMMITTEE", "posh.access"),
        Map.entry("AUDITOR", "hr.read catalogue.read inventory.read finance.read reports.read reports.review orders.read returns.read suppliers.read procurement.read receiving.read pricing.read maintenance.read ops.read crm.read deliveries.read")
    );

    public static String scopesFor(String role) {
        return BUNDLES.getOrDefault(role, BUNDLES.get("HR_EXECUTIVE"));
    }
}
