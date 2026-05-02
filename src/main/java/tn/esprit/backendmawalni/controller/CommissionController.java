package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.CommissionReportDTO;
import tn.esprit.backendmawalni.service.ICommissionService;

import java.util.List;

@RestController
@RequestMapping("/api/commissions")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class CommissionController {

    private final ICommissionService commissionService;

    /** Partner: get own commission report (last 6 months) */
    @GetMapping("/partner/{partnerEntrepriseId}")
    public ResponseEntity<CommissionReportDTO> getPartnerCommission(
            @PathVariable Long partnerEntrepriseId) {
        return ResponseEntity.ok(commissionService.getCommissionByPartner(partnerEntrepriseId));
    }

    /** Admin: all partners commission summary */
    @GetMapping("/all")
    public ResponseEntity<List<CommissionReportDTO>> getAllCommissions() {
        return ResponseEntity.ok(commissionService.getAllCommissions());
    }

    /** Partner / Admin: download PDF report */
    @GetMapping("/partner/{partnerEntrepriseId}/pdf")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable Long partnerEntrepriseId) {
        byte[] pdf = commissionService.generateCommissionPdf(partnerEntrepriseId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"commission-" + partnerEntrepriseId + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
