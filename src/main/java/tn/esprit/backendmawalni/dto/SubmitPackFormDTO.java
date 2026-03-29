package tn.esprit.backendmawalni.dto;

import lombok.Data;
import java.util.Map;

@Data
public class SubmitPackFormDTO {
    private Long packId;
    private Map<String, String> fields; // clé = fieldKey, valeur = valeur saisie
}
