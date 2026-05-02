package tn.esprit.backendmawalni.service;

import tn.esprit.backendmawalni.dto.CommissionReportDTO;

import java.util.List;

public interface ICommissionService {

    /** Semi-annual report for a specific partner */
    CommissionReportDTO getCommissionByPartner(Long partnerEntrepriseId);

    /** All partners summary for admin */
    List<CommissionReportDTO> getAllCommissions();

    /** PDF report for a specific partner */
    byte[] generateCommissionPdf(Long partnerEntrepriseId);
}
