package tn.esprit.backendmawalni.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class PartnerStatsDTO {
    // KPIs
    private long totalServices;
    private long totalOrders;
    private long pendingOrders;
    private long confirmedOrders;
    private long paidOrders;
    private double totalRevenue;
    private double pendingRevenue;

    // Orders by status
    private Map<String, Long> ordersByStatus;

    // Revenue per month (last 6)
    private List<String> monthLabels;
    private List<Double> revenuePerMonth;
    private List<Long>   ordersPerMonth;

    // Top services by orders
    private List<String> topServiceNames;
    private List<Long>   topServiceOrders;

    // Services by category
    private Map<String, Long> servicesByCategory;
}
