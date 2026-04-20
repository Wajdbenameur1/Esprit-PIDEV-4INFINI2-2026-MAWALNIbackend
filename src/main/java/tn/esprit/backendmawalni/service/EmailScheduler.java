package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.repository.ProjectRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * EmailScheduler — Fonctionnalité avancée : Scheduling automatique.
 *
 * Chaque lundi à 08h00, envoie à l'admin un digest HTML récapitulant :
 *  - Le nombre total de dossiers PENDING (à traiter urgence)
 *  - Les nouvelles soumissions de la semaine
 *  - Le nombre d'approuvées et rejetées cette semaine
 *
 * Activation requise : ajouter @EnableScheduling sur la classe principale.
 *
 * application.properties :
 *   app.admin-email=admin@mawalni.tn
 *   app.admin-name=Administrateur Mawalni
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailScheduler {

    private final ProjectRepository projectRepository;
    private final EmailService      emailService;

    @Value("${app.admin-email:ameni.bouazzi@esprit.tn}")
    private String adminEmail;

    @Value("${app.admin-name:Ameni Bouazzi}")
    private String adminName;

    /**
     * Digest hebdomadaire chaque lundi à 08h00.
     * Cron : "0 0 8 * * MON"
     */
    @Scheduled(cron = "0 23 11 * * MON")
    public void sendWeeklyPendingDigest() {
        log.info("[EmailScheduler] Génération du digest hebdomadaire admin (projets PENDING)...");

        List<Project> allProjects = projectRepository.findAll();
        LocalDateTime weekAgo     = LocalDateTime.now().minusDays(7);

        // Total des dossiers encore en attente de décision
        int totalPending = (int) allProjects.stream()
                .filter(p -> "PENDING".equalsIgnoreCase(p.getStatus()))
                .count();

        // Nouvelles soumissions créées dans les 7 derniers jours
        int newThisWeek = (int) allProjects.stream()
                .filter(p -> p.getCreatedAt() != null && p.getCreatedAt().isAfter(weekAgo))
                .count();

        // Approuvées cette semaine (décision prise dans les 7 derniers jours)
        int approvedThisWeek = (int) allProjects.stream()
                .filter(p -> "APPROVED".equalsIgnoreCase(p.getStatus())
                        && p.getDecisionDate() != null
                        && p.getDecisionDate().isAfter(weekAgo))
                .count();

        // Rejetées cette semaine
        int rejectedThisWeek = (int) allProjects.stream()
                .filter(p -> "REJECTED".equalsIgnoreCase(p.getStatus())
                        && p.getDecisionDate() != null
                        && p.getDecisionDate().isAfter(weekAgo))
                .count();

        try {
            emailService.sendWeeklyPendingDigestEmail(
                    adminEmail, adminName,
                    totalPending, newThisWeek,
                    approvedThisWeek, rejectedThisWeek
            );
            log.info("[EmailScheduler] Digest envoyé à {} — {} dossier(s) PENDING", adminEmail, totalPending);
        } catch (Exception e) {
            log.error("[EmailScheduler] Erreur digest: {}", e.getMessage());
        }
    }
}