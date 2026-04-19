package tn.esprit.backendmawalni.dto;

import lombok.Data;
import java.util.List;

/**
 * DTO de création / mise à jour d'un CreditPack.
 *
 * ── Nouveauté ──────────────────────────────────────────────────────────────
 *  minGuarantorAmount : montant minimum garant (en DT) exigé par ce pack.
 *  Envoyé par l'admin depuis le formulaire de création de pack.
 * ───────────────────────────────────────────────────────────────────────────
 */
@Data
public class CreditPackCreationDTO {

    /** Nom du pack (ex: "Crédit Auto"). Doit être unique. */
    private String name;

    /** Secteur économique (ex: "Automobile", "Immobilier"). */
    private String sector;

    /** Description détaillée du pack. */
    private String description;

    /**
     * Ratio utilisé pour le calcul du montant maximum.
     * Formule : maxAmount = guarantorAmount × maxRatioOnSalary
     * Valeur entre 0 et 1 (ex : 0.40 = 40 %).
     */
    private Double maxRatioOnSalary;

    /**
     * ★ NOUVEAU — Montant minimum que le garant doit justifier (en DT).
     * Si null ou 0, aucune restriction de montant minimum.
     */
    private Double minGuarantorAmount;

    /** Liste des noms de champs dynamiques à remplir par le client. */
    private List<String> fields;

    /** Liste des types de documents requis (ex: "SALARY_SLIP", "BANK_STATEMENT"). */
    private List<String> requiredDocuments;
}