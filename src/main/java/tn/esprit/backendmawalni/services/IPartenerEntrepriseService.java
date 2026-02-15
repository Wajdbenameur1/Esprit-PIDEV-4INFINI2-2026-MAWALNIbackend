package tn.esprit.backendmawalni.services;

import tn.esprit.backendmawalni.entities.PartnerEntreprise;

import java.time.LocalDateTime;
import java.util.List;

public interface IPartenerEntrepriseService {
    // CREATE
    PartnerEntreprise createPartnerEntreprise(PartnerEntreprise partnerEntreprise);

    // READ
    PartnerEntreprise getPartnerEntrepriseById(Long id);
    List<PartnerEntreprise> getAllPartnerEntreprises();
    List<PartnerEntreprise> getPartnerEntreprisesByUserId(Long userId);
    List<PartnerEntreprise> getPartnerEntreprisesBySector(String sector);

    // UPDATE
    PartnerEntreprise updatePartnerEntreprise(Long id, PartnerEntreprise partnerEntreprise);

    // DELETE
    void deletePartnerEntreprise(Long id);
}
