package tn.esprit.backendmawalni.service;

import tn.esprit.backendmawalni.dto.PartnerEntrepriseDTO;
import java.util.List;

public interface IPartenerEntrepriseService {

    PartnerEntrepriseDTO createPartnerEntreprise(PartnerEntrepriseDTO dto, String userEmail);
    PartnerEntrepriseDTO getPartnerEntrepriseById(Long id);
    List<PartnerEntrepriseDTO> getAllPartnerEntreprises();
    List<PartnerEntrepriseDTO> getPartnerEntreprisesByUserId(Long userId);
    List<PartnerEntrepriseDTO> getPartnerEntreprisesBySector(String sector);
    List<PartnerEntrepriseDTO> getMyPartnerEntreprises(String userEmail);
    PartnerEntrepriseDTO updatePartnerEntreprise(Long id, PartnerEntrepriseDTO dto);
    void deletePartnerEntreprise(Long id);
}