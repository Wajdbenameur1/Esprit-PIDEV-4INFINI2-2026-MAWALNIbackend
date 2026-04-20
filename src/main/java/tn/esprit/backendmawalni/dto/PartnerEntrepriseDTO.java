package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PartnerEntrepriseDTO {

    private Long partnerEntrepriseId;
    private String adresse;
    private String identification;
    private String companyName;
    private String patentePhoto;
    private String rnePhoto;
    private String sector;
    private String rib;
    private Long userId;

    // Informations supplémentaires (optionnel)
    private String userName;
    private List<ServiceDTO> services;
}