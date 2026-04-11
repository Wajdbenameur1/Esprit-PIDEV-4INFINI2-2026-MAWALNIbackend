package tn.esprit.backendmawalni.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RestockRequestDTO {
    @NotNull
    @Min(1)
    private Integer quantity;
}
