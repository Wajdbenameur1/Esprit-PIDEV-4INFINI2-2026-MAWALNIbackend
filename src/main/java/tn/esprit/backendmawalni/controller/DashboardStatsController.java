package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.DashboardStatsDTO;
import tn.esprit.backendmawalni.service.DashboardStatsService;

@RestController
@RequestMapping("/api/admin/stats")
@RequiredArgsConstructor
public class DashboardStatsController {

    private final DashboardStatsService statsService;

    @GetMapping
    public ResponseEntity<DashboardStatsDTO> getStats() {
        return ResponseEntity.ok(statsService.getStats());
    }
}
