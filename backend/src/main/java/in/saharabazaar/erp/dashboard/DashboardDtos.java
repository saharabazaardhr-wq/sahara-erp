package in.saharabazaar.erp.dashboard;

/** HR/CEO dashboard summary (Blueprint #01, #30). */
public final class DashboardDtos {
    private DashboardDtos() {}

    public record DashboardSummary(
            long totalEmployees, long activeEmployees, long onLeaveEmployees,
            long presentToday, long absentToday, long lateToday, long onLeaveToday,
            long openRequisitions, long pendingLeaves, long pendingAdvances,
            long complianceRed, long complianceAmber) {}
}
