package tn.esprit.backendmawalni.service;

import tn.esprit.backendmawalni.entities.PartnerEntreprise;
import java.util.List;

public interface IPartenerEntrepriseService {

    PartnerEntreprise createPartnerEntreprise(PartnerEntreprise partnerEntreprise, String userEmail);

    PartnerEntreprise getPartnerEntrepriseById(Long id);
    List<PartnerEntreprise> getAllPartnerEntreprises();
    List<PartnerEntreprise> getPartnerEntreprisesByUserId(Long userId);
    List<PartnerEntreprise> getPartnerEntreprisesBySector(String sector);

    // ✅ Partenaires du user connecté → pour le dropdown du formulaire service
    List<PartnerEntreprise> getMyPartnerEntreprises(String userEmail);

    PartnerEntreprise updatePartnerEntreprise(Long id, PartnerEntreprise partnerEntreprise);
    void deletePartnerEntreprise(Long id);
}