package tn.esprit.backendmawalni.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreditPackDTO {

    private Long packId;
    private String name;
    private String sector;
    private String description;
    private Double maxRatioOnSalary;
    private Long userId; // L’admin qui crée le pack, optionnel

}
