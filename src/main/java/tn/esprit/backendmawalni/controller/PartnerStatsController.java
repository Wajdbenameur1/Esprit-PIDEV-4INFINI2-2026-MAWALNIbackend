package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.PartnerStatsDTO;
import tn.esprit.backendmawalni.entities.Command;
import tn.esprit.backendmawalni.entities.Payment;
import tn.esprit.backendmawalni.entities.Service;
import tn.esprit.backendmawalni.entities.enums.CommandStatus;
import tn.esprit.backendmawalni.entities.enums.PaymentStatus;
import tn.esprit.backendmawalni.repository.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/partner/stats")
@RequiredArgsConstructor
public class PartnerStatsController {

    private final UserRepository              userRepo;
    private final PartnerEntrepriseRepository partnerRepo;
    private final ServiceRepository           serviceRepo;
    private final CommandRepository           commandRepo;
    private final PaymentRepository           paymentRepo;

    @GetMapping
    public ResponseEntity<PartnerStatsDTO> getStats(
            @AuthenticationPrincipal UserDetails userDetails) {

        // Resolve partner entreprises for this user
        var user = userRepo.findByEmail(userDetails.getUsername()).orElseThrow();
        var enterprises = partnerRepo.findByUserId(user.getUserId());

        if (enterprises.isEmpty()) {
            return ResponseEntity.ok(PartnerStatsDTO.builder()
                    .totalServices(0).totalOrders(0).pendingOrders(0)
                    .confirmedOrders(0).paidOrders(0).totalRevenue(0).pendingRevenue(0)
                    .ordersByStatus(Map.of()).monthLabels(List.of())
                    .revenuePerMonth(List.of()).ordersPerMonth(List.of())
                    .topServiceNames(List.of()).topServiceOrders(List.of())
                    .servicesByCategory(Map.of()).build());
        }

        // Collect all services and commands across all enterprises
        List<Service> allServices = new ArrayList<>();
        List<Command> allCommands = new ArrayList<>();
        List<Payment> allPayments = new ArrayList<>();

        for (var ent : enterprises) {
            allServices.addAll(serviceRepo.findByPartnerEntrepriseId(ent.getPartnerEntrepriseId()));
            allCommands.addAll(commandRepo.findByPartnerEntrepriseId(ent.getPartnerEntrepriseId()));
            allPayments.addAll(paymentRepo.findByPartnerEntrepriseId(ent.getPartnerEntrepriseId()));
        }

        // KPIs
        long totalServices   = allServices.size();
        long totalOrders     = allCommands.size();
        long pendingOrders   = allCommands.stream().filter(c -> c.getStatus() == CommandStatus.PENDING).count();
        long confirmedOrders = allCommands.stream().filter(c -> c.getStatus() == CommandStatus.CONFIRMED).count();
        long paidOrders      = allCommands.stream().filter(c -> c.getStatus() == CommandStatus.PAID).count();

        double totalRevenue = allPayments.stream()
                .filter(p -> p.getStatus() == PaymentStatus.SUCCESS)
                .mapToDouble(p -> parseDouble(p.getAmount())).sum();

        double pendingRevenue = allCommands.stream()
                .filter(c -> c.getStatus() == CommandStatus.CONFIRMED || c.getStatus() == CommandStatus.PENDING)
                .mapToDouble(c -> parseDouble(c.getAmount())).sum();

        // Orders by status
        Map<String, Long> ordersByStatus = allCommands.stream()
                .filter(c -> c.getStatus() != null)
                .collect(Collectors.groupingBy(c -> c.getStatus().name(), Collectors.counting()));

        // Revenue & orders per month (last 6)
        LocalDate now = LocalDate.now();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM yyyy");
        List<String> monthLabels    = new ArrayList<>();
        List<Double> revenuePerMonth = new ArrayList<>();
        List<Long>   ordersPerMonth  = new ArrayList<>();

        for (int i = 5; i >= 0; i--) {
            LocalDate month = now.minusMonths(i);
            monthLabels.add(month.format(fmt));
            int y = month.getYear(), m = month.getMonthValue();

            revenuePerMonth.add(allPayments.stream()
                    .filter(p -> p.getStatus() == PaymentStatus.SUCCESS
                            && p.getCreatedAt() != null
                            && p.getCreatedAt().getYear() == y
                            && p.getCreatedAt().getMonthValue() == m)
                    .mapToDouble(p -> parseDouble(p.getAmount())).sum());

            ordersPerMonth.add(allCommands.stream()
                    .filter(c -> c.getCreatedAt() != null
                            && c.getCreatedAt().getYear() == y
                            && c.getCreatedAt().getMonthValue() == m)
                    .count());
        }

        // Top 5 services by orders
        Map<Long, Long> ordersByService = allCommands.stream()
                .filter(c -> c.getService() != null)
                .collect(Collectors.groupingBy(c -> c.getService().getServiceId(), Collectors.counting()));

        List<Service> top5 = allServices.stream()
                .sorted(Comparator.comparingLong(s -> -ordersByService.getOrDefault(s.getServiceId(), 0L)))
                .limit(5).collect(Collectors.toList());

        List<String> topServiceNames  = top5.stream().map(Service::getNameService).collect(Collectors.toList());
        List<Long>   topServiceOrders = top5.stream().map(s -> ordersByService.getOrDefault(s.getServiceId(), 0L)).collect(Collectors.toList());

        // Services by category
        Map<String, Long> servicesByCategory = allServices.stream()
                .filter(s -> s.getCategory() != null && !s.getCategory().isBlank())
                .collect(Collectors.groupingBy(Service::getCategory, Collectors.counting()));

        return ResponseEntity.ok(PartnerStatsDTO.builder()
                .totalServices(totalServices)
                .totalOrders(totalOrders)
                .pendingOrders(pendingOrders)
                .confirmedOrders(confirmedOrders)
                .paidOrders(paidOrders)
                .totalRevenue(Math.round(totalRevenue * 100.0) / 100.0)
                .pendingRevenue(Math.round(pendingRevenue * 100.0) / 100.0)
                .ordersByStatus(ordersByStatus)
                .monthLabels(monthLabels)
                .revenuePerMonth(revenuePerMonth)
                .ordersPerMonth(ordersPerMonth)
                .topServiceNames(topServiceNames)
                .topServiceOrders(topServiceOrders)
                .servicesByCategory(servicesByCategory)
                .build());
    }

    private double parseDouble(String s) {
        try { return s != null ? Double.parseDouble(s) : 0; } catch (Exception e) { return 0; }
    }
}
