package tn.esprit.backendmawalni.dto;

public class CreditPackDTO {

    private Long packId;
    private String name;
    private String sector;
    private String description;
    private Double maxRatioOnSalary;
    private Long userId; // L’admin qui crée le pack, optionnel

    // ─── Getters & Setters ───
    public Long getPackId() { return packId; }
    public void setPackId(Long packId) { this.packId = packId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSector() { return sector; }
    public void setSector(String sector) { this.sector = sector; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Double getMaxRatioOnSalary() { return maxRatioOnSalary; }
    public void setMaxRatioOnSalary(Double maxRatioOnSalary) { this.maxRatioOnSalary = maxRatioOnSalary; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
}
