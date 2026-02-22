// src/main/java/tn/esprit/backendmawalni/dto/CreditPackCreationDTO.java
package tn.esprit.backendmawalni.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class CreditPackCreationDTO {
    private String name;
    private String sector;
    private String description;
    private Double maxRatioOnSalary;
    private List<String> fields;
    private List<String> requiredDocuments;
}