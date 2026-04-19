package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.FinancialReportDTO;
import tn.esprit.backendmawalni.entities.FinancialSnapshot;
import tn.esprit.backendmawalni.service.FinancialSnapshotService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/financial")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class FinancialSnapshotController {

    private final FinancialSnapshotService service;

    /**
     * Real-time report — no save
     * GET /api/financial/projects/{id}/live
     */
    @GetMapping("/projects/{id}/live")
    public ResponseEntity<FinancialReportDTO> getLive(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(service.computeLive(id));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * Compute + save in FinancialSnapshot
     * POST /api/financial/projects/{id}/snapshot
     */
    @PostMapping("/projects/{id}/snapshot")
    public ResponseEntity<?> saveSnapshot(@PathVariable Long id) {
        try {
            FinancialReportDTO dto = service.computeAndSave(id);
            return ResponseEntity.ok(Map.of("success", true, "report", dto));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500)
                    .body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    /**
     * Raw snapshot history (FinancialSnapshot entity)
     * GET /api/financial/projects/{id}/history
     */
    @GetMapping("/projects/{id}/history")
    public ResponseEntity<List<FinancialSnapshot>> getHistory(@PathVariable Long id) {
        return ResponseEntity.ok(service.getHistory(id));
    }

    /**
     * Enriched snapshot history (with all KPIs recomputed)
     * GET /api/financial/projects/{id}/history/enriched
     */
    @GetMapping("/projects/{id}/history/enriched")
    public ResponseEntity<List<FinancialReportDTO>> getHistoryEnriched(@PathVariable Long id) {
        return ResponseEntity.ok(service.getHistoryEnriched(id));
    }
}