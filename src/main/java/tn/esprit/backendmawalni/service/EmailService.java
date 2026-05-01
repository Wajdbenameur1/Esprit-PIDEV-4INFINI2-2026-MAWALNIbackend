package tn.esprit.backendmawalni.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.frontend-url:http://localhost:4200}")
    private String frontendUrl;

    @Value("${spring.mail.username}")
    private String fromEmail;

    // ─── Email d'activation de compte ────────────────────────────────────────
    @Async
    public void sendActivationEmail(String toEmail, String userName, String token) {
        String link = frontendUrl + "/auth/activate?token=" + token;
        sendHtmlEmail(toEmail, "Activate your Mawalni account",
                buildActivationHtml(userName, link));
    }

    // ─── Email de réinitialisation du mot de passe ───────────────────────────
    @Async
    public void sendPasswordResetEmail(String toEmail, String userName, String token) {
        String link = frontendUrl + "/auth/reset-password?token=" + token;
        sendHtmlEmail(toEmail, "Reset your Mawalni password",
                buildResetPasswordHtml(userName, link));
    }

    // ─── Email de bienvenue avec identifiants (créé par un admin) ────────────
    @Async
    public void sendWelcomeCredentialsEmail(String toEmail, String userName,
                                            String plainPassword, String role) {
        sendHtmlEmail(toEmail, "Welcome to Mawalni — Your account is ready",
                buildWelcomeCredentialsHtml(userName, toEmail, plainPassword, role));
    }

    // ─── Mot de passe changé par un admin ────────────────────────────────────
    @Async
    public void sendPasswordChangedByAdminEmail(String toEmail, String userName, String newPassword) {
        String loginUrl = frontendUrl + "/auth/login";
        String html = """
            <!DOCTYPE html><html lang="en"><head><meta charset="UTF-8"/></head>
            <body style="margin:0;padding:0;background:#f4f6f9;font-family:'Segoe UI',Arial,sans-serif;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:40px 0;">
                <tr><td align="center">
                  <table width="600" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;overflow:hidden;
                                box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                    <tr><td style="background:linear-gradient(135deg,#fb6340,#fbb140);
                                   padding:40px;text-align:center;">
                      <h1 style="color:#fff;margin:0;font-size:28px;">Mawalni</h1>
                      <p style="color:rgba(255,255,255,0.9);margin:8px 0 0;font-size:14px;">Password Updated</p>
                    </td></tr>
                    <tr><td style="padding:48px 48px 32px;">
                      <h2 style="color:#2d3748;margin:0 0 16px;">Hello, %s!</h2>
                      <p style="color:#718096;font-size:15px;line-height:1.7;margin:0 0 24px;">
                        An administrator has updated your account password. Here are your new credentials:
                      </p>
                      <table width="100%%" cellpadding="0" cellspacing="0"
                             style="background:#f8fafc;border:1px solid #e2e8f0;
                                    border-radius:10px;margin-bottom:28px;">
                        <tr><td style="padding:24px 28px;">
                          <p style="margin:0 0 6px;color:#a0aec0;font-size:11px;
                                    text-transform:uppercase;letter-spacing:1px;font-weight:600;">Email address</p>
                          <p style="margin:0 0 20px;color:#2d3748;font-size:16px;font-weight:600;">%s</p>
                          <p style="margin:0 0 6px;color:#a0aec0;font-size:11px;
                                    text-transform:uppercase;letter-spacing:1px;font-weight:600;">New password</p>
                          <p style="margin:0;background:#2d3748;color:#68d391;
                                    font-family:'Courier New',monospace;font-size:20px;
                                    font-weight:700;letter-spacing:3px;padding:12px 16px;
                                    border-radius:6px;display:inline-block;">%s</p>
                        </td></tr>
                      </table>
                      <table width="100%%" cellpadding="0" cellspacing="0">
                        <tr><td align="center" style="padding-bottom:28px;">
                          <a href="%s"
                             style="display:inline-block;
                                    background:linear-gradient(135deg,#fb6340,#fbb140);
                                    color:#fff;text-decoration:none;
                                    padding:16px 48px;border-radius:50px;
                                    font-size:16px;font-weight:600;">
                            &#128274; &nbsp;Sign in with new password
                          </a>
                        </td></tr>
                      </table>
                      <div style="background:#fff5f5;border-left:4px solid #fc8181;
                                  border-radius:6px;padding:14px 18px;">
                        <p style="margin:0;color:#c53030;font-size:13px;line-height:1.6;">
                          &#9888; &nbsp;<strong>Security notice:</strong>
                          If you did not expect this change, contact your administrator immediately.
                        </p>
                      </div>
                    </td></tr>
                    <tr><td style="padding:20px 48px;text-align:center;
                                   border-top:1px solid #e2e8f0;background:#f8fafc;">
                      <p style="color:#a0aec0;font-size:12px;margin:0;">
                        &copy; 2024 Mawalni &mdash; All rights reserved.
                      </p>
                    </td></tr>
                  </table>
                </td></tr>
              </table>
            </body></html>
        """.formatted(userName, toEmail, newPassword, loginUrl);

        sendHtmlEmail(toEmail, "Your Mawalni password has been updated", html);
    }

    // ════════════════════════════════════════════════════════════════════════
    // Notifications clients & digest admin
    // ════════════════════════════════════════════════════════════════════════

    // ─── 1. Client : nouveau pack disponible ─────────────────────────────────
    @Async
    public void sendNewPackAvailableEmail(String toEmail, String clientName,
                                          String packName, String sector,
                                          String description) {
        String link = frontendUrl + "/packs";
        String sectorDisplay = (sector != null && !sector.isBlank()) ? sector : "Général";
        String descDisplay   = (description != null && !description.isBlank())
                ? description : "Découvrez ce nouveau pack de financement adapté à vos besoins.";

        String html = """
            <!DOCTYPE html><html lang="fr"><head><meta charset="UTF-8"/></head>
            <body style="margin:0;padding:0;background:#f4f6f9;font-family:'Segoe UI',Arial,sans-serif;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:40px 0;">
                <tr><td align="center">
                  <table width="600" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                    <tr>
                      <td style="background:linear-gradient(135deg,#2dce89,#2dcec1);padding:40px;text-align:center;">
                        <h1 style="color:#fff;margin:0;font-size:28px;font-weight:700;">Mawalni</h1>
                        <p style="color:rgba(255,255,255,0.9);margin:8px 0 0;font-size:14px;">🎉 Nouveau pack disponible !</p>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:48px 48px 36px;">
                        <h2 style="color:#2d3748;margin:0 0 12px;font-size:22px;">Bonjour, %s !</h2>
                        <p style="color:#718096;font-size:15px;line-height:1.7;margin:0 0 28px;">
                          Un nouveau pack de crédit vient d'être ajouté sur la plateforme Mawalni.
                          Il est peut-être fait pour vous !
                        </p>
                        <table width="100%%" cellpadding="0" cellspacing="0"
                               style="background:linear-gradient(135deg,#f0fff4,#e6fffa);border:1px solid #9ae6b4;
                                      border-radius:12px;margin-bottom:28px;">
                          <tr>
                            <td style="padding:28px 32px;">
                              <p style="margin:0 0 4px;color:#276749;font-size:11px;font-weight:700;
                                         text-transform:uppercase;letter-spacing:1.5px;">Nouveau pack</p>
                              <p style="margin:0 0 16px;color:#1a202c;font-size:22px;font-weight:700;">%s</p>
                              <p style="margin:0 0 4px;color:#276749;font-size:11px;font-weight:700;
                                         text-transform:uppercase;letter-spacing:1.5px;">Secteur</p>
                              <p style="margin:0 0 16px;">
                                <span style="display:inline-block;background:#c6f6d5;color:#276749;
                                             font-size:13px;font-weight:600;padding:4px 14px;border-radius:50px;">
                                  %s
                                </span>
                              </p>
                              <p style="margin:0 0 4px;color:#276749;font-size:11px;font-weight:700;
                                         text-transform:uppercase;letter-spacing:1.5px;">Description</p>
                              <p style="margin:0;color:#4a5568;font-size:14px;line-height:1.6;">%s</p>
                            </td>
                          </tr>
                        </table>
                        <table width="100%%" cellpadding="0" cellspacing="0">
                          <tr>
                            <td align="center" style="padding-bottom:16px;">
                              <a href="%s"
                                 style="display:inline-block;background:linear-gradient(135deg,#2dce89,#2dcec1);
                                        color:#fff;text-decoration:none;padding:16px 48px;
                                        border-radius:50px;font-size:16px;font-weight:600;">
                                🚀 &nbsp;Découvrir ce pack
                              </a>
                            </td>
                          </tr>
                        </table>
                        <p style="color:#a0aec0;font-size:13px;text-align:center;margin:8px 0 0;">
                          Connectez-vous à votre espace client pour soumettre une demande.
                        </p>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:20px 48px;text-align:center;border-top:1px solid #e2e8f0;background:#f8fafc;">
                        <p style="color:#a0aec0;font-size:12px;margin:0;">
                          Vous recevez cet email car vous êtes client Mawalni.<br/>
                          &copy; 2025 Mawalni Microfinance
                        </p>
                      </td>
                    </tr>
                  </table>
                </td></tr>
              </table>
            </body></html>
        """.formatted(clientName, packName, sectorDisplay, descDisplay, link);

        sendHtmlEmail(toEmail, "🎉 Nouveau pack disponible : " + packName + " — Mawalni", html);
    }

    // ─── 2. Client : demande approuvée ───────────────────────────────────────
    @Async
    public void sendProjectApprovedEmail(String toEmail, String clientName,
                                         Long projectId, String packName,
                                         Double maxAmount, String adminComment) {
        String link = frontendUrl + "/my-projects/" + projectId;
        String amountDisplay = (maxAmount != null && maxAmount > 0)
                ? String.format("%.0f DT", maxAmount) : "À définir";

        // ── FIX : pas de .formatted() ici, donc pas besoin de %% ──
        // On construit le bloc via simple concaténation pour éviter
        // que ses % internes ne soient interprétés par le .formatted() du template.
        String commentBlock = (adminComment != null && !adminComment.isBlank())
                ? "<div style=\"background:#f0fff4;border-left:4px solid #48bb78;border-radius:6px;"
                + "padding:14px 18px;margin-top:20px;\">"
                + "<p style=\"margin:0;color:#276749;font-size:13px;line-height:1.6;\">"
                + "<strong>Message de l'équipe Mawalni :</strong><br/>" + adminComment
                + "</p></div>"
                : "";

        String html = """
            <!DOCTYPE html><html lang="fr"><head><meta charset="UTF-8"/></head>
            <body style="margin:0;padding:0;background:#f4f6f9;font-family:'Segoe UI',Arial,sans-serif;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:40px 0;">
                <tr><td align="center">
                  <table width="600" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                    <tr>
                      <td style="background:linear-gradient(135deg,#38a169,#48bb78);padding:40px;text-align:center;">
                        <div style="width:64px;height:64px;background:rgba(255,255,255,0.25);border-radius:50%%;
                                    margin:0 auto 16px;line-height:64px;font-size:30px;">✅</div>
                        <h1 style="color:#fff;margin:0;font-size:28px;font-weight:700;">Mawalni</h1>
                        <p style="color:rgba(255,255,255,0.9);margin:8px 0 0;font-size:15px;font-weight:600;">
                          Votre demande est approuvée !
                        </p>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:48px 48px 36px;">
                        <h2 style="color:#2d3748;margin:0 0 12px;font-size:22px;">Félicitations, %s ! 🎊</h2>
                        <p style="color:#718096;font-size:15px;line-height:1.7;margin:0 0 28px;">
                          Bonne nouvelle ! Votre demande de crédit a été examinée et
                          <strong style="color:#38a169;">approuvée</strong> par notre équipe.
                        </p>
                        <table width="100%%" cellpadding="0" cellspacing="0"
                               style="background:#f0fff4;border:1px solid #9ae6b4;border-radius:12px;margin-bottom:24px;">
                          <tr>
                            <td style="padding:24px 28px;">
                              <table width="100%%">
                                <tr>
                                  <td style="color:#718096;font-size:13px;padding-bottom:10px;">Pack de crédit</td>
                                  <td style="text-align:right;font-size:15px;font-weight:600;color:#2d3748;
                                             padding-bottom:10px;">%s</td>
                                </tr>
                                <tr>
                                  <td style="color:#718096;font-size:13px;padding-bottom:10px;">Référence dossier</td>
                                  <td style="text-align:right;font-size:15px;font-weight:600;color:#2d3748;
                                             padding-bottom:10px;">#%d</td>
                                </tr>
                                <tr>
                                  <td style="color:#718096;font-size:13px;">Montant accordé</td>
                                  <td style="text-align:right;font-size:20px;font-weight:800;color:#38a169;">%s</td>
                                </tr>
                              </table>
                            </td>
                          </tr>
                        </table>
                        %s
                        <table width="100%%" cellpadding="0" cellspacing="0" style="margin-top:24px;">
                          <tr>
                            <td align="center">
                              <a href="%s"
                                 style="display:inline-block;background:linear-gradient(135deg,#38a169,#48bb78);
                                        color:#fff;text-decoration:none;padding:16px 48px;
                                        border-radius:50px;font-size:16px;font-weight:600;">
                                📋 &nbsp;Voir mon dossier
                              </a>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:20px 48px;text-align:center;border-top:1px solid #e2e8f0;background:#f8fafc;">
                        <p style="color:#a0aec0;font-size:12px;margin:0;">
                          &copy; 2025 Mawalni Microfinance &mdash; Tous droits réservés.
                        </p>
                      </td>
                    </tr>
                  </table>
                </td></tr>
              </table>
            </body></html>
        """.formatted(clientName, packName, projectId, amountDisplay, commentBlock, link);

        sendHtmlEmail(toEmail, "✅ Votre demande #" + projectId + " est approuvée — Mawalni", html);
    }

    // ─── 3. Client : demande rejetée ─────────────────────────────────────────
    @Async
    public void sendProjectRejectedEmail(String toEmail, String clientName,
                                         Long projectId, String packName,
                                         String adminComment) {
        String link = frontendUrl + "/packs";

        // ── FIX : concaténation simple → aucun % interprété par .formatted() ──
        String commentBlock = (adminComment != null && !adminComment.isBlank())
                ? "<div style=\"background:#fff5f5;border-left:4px solid #fc8181;border-radius:6px;"
                + "padding:14px 18px;margin:20px 0;\">"
                + "<p style=\"margin:0;color:#c53030;font-size:13px;line-height:1.6;\">"
                + "<strong>Motif indiqué par notre équipe :</strong><br/>" + adminComment
                + "</p></div>"
                : "<div style=\"background:#fff5f5;border-left:4px solid #fc8181;border-radius:6px;"
                + "padding:14px 18px;margin:20px 0;\">"
                + "<p style=\"margin:0;color:#c53030;font-size:13px;\">"
                + "Votre dossier n'a pas répondu aux critères d'éligibilité requis pour ce pack."
                + "</p></div>";

        String html = """
            <!DOCTYPE html><html lang="fr"><head><meta charset="UTF-8"/></head>
            <body style="margin:0;padding:0;background:#f4f6f9;font-family:'Segoe UI',Arial,sans-serif;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:40px 0;">
                <tr><td align="center">
                  <table width="600" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                    <tr>
                      <td style="background:linear-gradient(135deg,#e53e3e,#f56565);padding:40px;text-align:center;">
                        <div style="width:64px;height:64px;background:rgba(255,255,255,0.2);border-radius:50%%;
                                    margin:0 auto 16px;line-height:64px;font-size:30px;">❌</div>
                        <h1 style="color:#fff;margin:0;font-size:28px;font-weight:700;">Mawalni</h1>
                        <p style="color:rgba(255,255,255,0.9);margin:8px 0 0;font-size:15px;">
                          Décision sur votre demande
                        </p>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:48px 48px 36px;">
                        <h2 style="color:#2d3748;margin:0 0 12px;font-size:22px;">Bonjour, %s</h2>
                        <p style="color:#718096;font-size:15px;line-height:1.7;margin:0 0 8px;">
                          Après examen de votre dossier, nous avons le regret de vous informer que
                          votre demande de crédit <strong>« %s »</strong> (référence <strong>#%d</strong>)
                          n'a pas pu être <strong style="color:#e53e3e;">approuvée</strong> pour le moment.
                        </p>
                        %s
                        <div style="background:#fffbeb;border-left:4px solid #f6ad55;border-radius:6px;
                                    padding:14px 18px;margin-bottom:24px;">
                          <p style="margin:0;color:#92400e;font-size:13px;line-height:1.6;">
                            💡 &nbsp;<strong>Bonne nouvelle :</strong> vous pouvez corriger votre dossier
                            et soumettre une nouvelle demande sur un autre pack adapté à votre situation.
                          </p>
                        </div>
                        <table width="100%%" cellpadding="0" cellspacing="0">
                          <tr>
                            <td align="center">
                              <a href="%s"
                                 style="display:inline-block;background:linear-gradient(135deg,#5e72e4,#825ee4);
                                        color:#fff;text-decoration:none;padding:16px 48px;
                                        border-radius:50px;font-size:16px;font-weight:600;">
                                🔍 &nbsp;Voir les autres packs
                              </a>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:20px 48px;text-align:center;border-top:1px solid #e2e8f0;background:#f8fafc;">
                        <p style="color:#a0aec0;font-size:12px;margin:0;">
                          &copy; 2025 Mawalni Microfinance &mdash; Tous droits réservés.
                        </p>
                      </td>
                    </tr>
                  </table>
                </td></tr>
              </table>
            </body></html>
        """.formatted(clientName, packName, projectId, commentBlock, link);

        sendHtmlEmail(toEmail, "❌ Décision sur votre demande #" + projectId + " — Mawalni", html);
    }

    // ─── 4. Admin : digest hebdomadaire (projets PENDING) ────────────────────
    @Async
    public void sendWeeklyPendingDigestEmail(String adminEmail, String adminName,
                                             int totalPending, int newThisWeek,
                                             int approvedThisWeek, int rejectedThisWeek) {
        String link = frontendUrl + "/admin/projects";

        String html = """
            <!DOCTYPE html><html lang="fr"><head><meta charset="UTF-8"/></head>
            <body style="margin:0;padding:0;background:#f4f6f9;font-family:'Segoe UI',Arial,sans-serif;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:40px 0;">
                <tr><td align="center">
                  <table width="600" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                    <tr>
                      <td style="background:linear-gradient(135deg,#434190,#553c9a);padding:40px;text-align:center;">
                        <h1 style="color:#fff;margin:0;font-size:28px;font-weight:700;">Mawalni</h1>
                        <p style="color:rgba(255,255,255,0.85);margin:8px 0 0;font-size:14px;">
                          📊 Rapport hebdomadaire — Demandes en attente
                        </p>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:48px 48px 36px;">
                        <h2 style="color:#2d3748;margin:0 0 8px;font-size:22px;">Bonjour, %s !</h2>
                        <p style="color:#718096;font-size:15px;line-height:1.7;margin:0 0 32px;">
                          Voici le récapitulatif des demandes de crédit pour la semaine écoulée.
                          Des dossiers nécessitent votre attention.
                        </p>
                        <table width="100%%" cellpadding="0" cellspacing="0"
                               style="background:linear-gradient(135deg,#fffbeb,#fef3c7);border:2px solid #f6ad55;
                                      border-radius:12px;margin-bottom:24px;">
                          <tr>
                            <td style="padding:28px 32px;text-align:center;">
                              <p style="margin:0 0 8px;color:#92400e;font-size:13px;font-weight:700;
                                         text-transform:uppercase;letter-spacing:1.5px;">
                                ⏳ Dossiers en attente de traitement
                              </p>
                              <p style="margin:0;color:#78350f;font-size:56px;font-weight:800;line-height:1;">%d</p>
                              <p style="margin:8px 0 0;color:#92400e;font-size:14px;">demande(s) PENDING à examiner</p>
                            </td>
                          </tr>
                        </table>
                        <p style="color:#4a5568;font-size:14px;font-weight:700;margin:0 0 12px;">Cette semaine :</p>
                        <table width="100%%" cellpadding="0" cellspacing="0" style="margin-bottom:28px;">
                          <tr>
                            <td width="33%%" style="padding:6px;">
                              <div style="background:#ebf8ff;border:1px solid #bee3f8;border-radius:10px;
                                          padding:16px;text-align:center;">
                                <p style="margin:0;font-size:26px;font-weight:700;color:#2b6cb0;">%d</p>
                                <p style="margin:4px 0 0;font-size:12px;color:#4299e1;font-weight:600;">Nouvelles soumissions</p>
                              </div>
                            </td>
                            <td width="33%%" style="padding:6px;">
                              <div style="background:#f0fff4;border:1px solid #9ae6b4;border-radius:10px;
                                          padding:16px;text-align:center;">
                                <p style="margin:0;font-size:26px;font-weight:700;color:#276749;">%d</p>
                                <p style="margin:4px 0 0;font-size:12px;color:#48bb78;font-weight:600;">Approuvées</p>
                              </div>
                            </td>
                            <td width="33%%" style="padding:6px;">
                              <div style="background:#fff5f5;border:1px solid #feb2b2;border-radius:10px;
                                          padding:16px;text-align:center;">
                                <p style="margin:0;font-size:26px;font-weight:700;color:#9b2c2c;">%d</p>
                                <p style="margin:4px 0 0;font-size:12px;color:#e53e3e;font-weight:600;">Rejetées</p>
                              </div>
                            </td>
                          </tr>
                        </table>
                        <table width="100%%" cellpadding="0" cellspacing="0">
                          <tr>
                            <td align="center">
                              <a href="%s"
                                 style="display:inline-block;background:linear-gradient(135deg,#434190,#553c9a);
                                        color:#fff;text-decoration:none;padding:16px 48px;
                                        border-radius:50px;font-size:16px;font-weight:600;">
                                📋 &nbsp;Traiter les demandes
                              </a>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:20px 48px;text-align:center;border-top:1px solid #e2e8f0;background:#f8fafc;">
                        <p style="color:#a0aec0;font-size:12px;margin:0;">
                          Cet email est envoyé automatiquement chaque lundi à 08h00.<br/>
                          &copy; 2025 Mawalni Microfinance &mdash; Tous droits réservés.
                        </p>
                      </td>
                    </tr>
                  </table>
                </td></tr>
              </table>
            </body></html>
        """.formatted(adminName, totalPending, newThisWeek, approvedThisWeek, rejectedThisWeek, link);

        sendHtmlEmail(adminEmail, "📊 Rapport hebdomadaire — " + totalPending + " dossier(s) en attente — Mawalni", html);
    }

    // ─── Rappel de paiement (avant échéance) ─────────────────────────────────
    @Async
    public void sendPaymentReminderEmail(String toEmail, String userName,
                                         long loanId, int month,
                                         double amount, String dueDate, int daysLeft) {
        String payUrl = frontendUrl + "/client/microloans/" + loanId + "/plan";
        String urgency = daysLeft == 1 ? "DEMAIN" : "dans " + daysLeft + " jour(s)";
        String html = """
            <!DOCTYPE html><html lang="fr"><head><meta charset="UTF-8"/></head>
            <body style="margin:0;padding:0;background:#f4f6f9;font-family:'Segoe UI',Arial,sans-serif;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:40px 0;">
                <tr><td align="center">
                  <table width="600" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                    <tr><td style="background:linear-gradient(135deg,#1D6AE5,#3B82F6);padding:36px;text-align:center;">
                      <h1 style="color:#fff;margin:0;font-size:26px;font-weight:800;">Mawalni</h1>
                      <p style="color:rgba(255,255,255,0.85);margin:6px 0 0;font-size:13px;">Rappel de paiement</p>
                    </td></tr>
                    <tr><td style="padding:40px 48px;">
                      <h2 style="color:#0F172A;margin:0 0 12px;font-size:20px;">Bonjour, %s 👋</h2>
                      <p style="color:#64748B;font-size:15px;line-height:1.7;margin:0 0 24px;">
                        Votre échéance <strong>#%d</strong> du prêt <strong>MWL-%06d</strong> arrive
                        <strong style="color:#1D6AE5;">%s</strong>.
                      </p>
                      <table width="100%%" cellpadding="0" cellspacing="0"
                             style="background:#EFF6FF;border:1px solid #BFDBFE;border-radius:10px;margin-bottom:28px;">
                        <tr><td style="padding:20px 24px;">
                          <table width="100%%"><tr>
                            <td style="color:#64748B;font-size:13px;">Montant dû</td>
                            <td style="text-align:right;font-size:20px;font-weight:800;color:#1D6AE5;">%s TND</td>
                          </tr><tr>
                            <td style="color:#64748B;font-size:13px;padding-top:8px;">Date d'échéance</td>
                            <td style="text-align:right;font-size:14px;font-weight:600;color:#0F172A;padding-top:8px;">%s</td>
                          </tr></table>
                        </td></tr>
                      </table>
                      <table width="100%%" cellpadding="0" cellspacing="0">
                        <tr><td align="center" style="padding-bottom:24px;">
                          <a href="%s" style="background:linear-gradient(135deg,#1D6AE5,#2563EB);color:#fff;
                             text-decoration:none;padding:14px 40px;border-radius:50px;
                             font-size:15px;font-weight:700;display:inline-block;">
                            💳 &nbsp;Payer maintenant
                          </a>
                        </td></tr>
                      </table>
                      <div style="background:#FFFBEB;border-left:4px solid #F59E0B;border-radius:6px;padding:12px 16px;">
                        <p style="margin:0;color:#92400E;font-size:13px;">
                          ⚠️ &nbsp;Tout retard entraîne une <strong>pénalité de 1.25%%</strong> par mois sur le montant dû.
                        </p>
                      </div>
                    </td></tr>
                    <tr><td style="padding:20px 48px;text-align:center;border-top:1px solid #E2E8F0;background:#F8FAFF;">
                      <p style="color:#94A3B8;font-size:12px;margin:0;">© 2026 Mawalni Microfinance S.A.</p>
                    </td></tr>
                  </table>
                </td></tr>
              </table>
            </body></html>
        """.formatted(userName, month, loanId, urgency,
                String.format("%.2f", amount).replace(".", ","), dueDate, payUrl);

        sendHtmlEmail(toEmail,
                "⏰ Rappel : Échéance #" + month + " due " + urgency + " — " + String.format("%.2f", amount) + " TND",
                html);
    }

    // ─── Alerte pénalité (après dépassement) ─────────────────────────────────
    @Async
    public void sendPenaltyAlertEmail(String toEmail, String userName,
                                      long loanId, int month,
                                      double baseAmount, double penalty, String dueDate) {
        String payUrl = frontendUrl + "/client/microloans/" + loanId + "/plan";
        double total  = Math.round((baseAmount + penalty) * 100.0) / 100.0;
        String html = """
            <!DOCTYPE html><html lang="fr"><head><meta charset="UTF-8"/></head>
            <body style="margin:0;padding:0;background:#f4f6f9;font-family:'Segoe UI',Arial,sans-serif;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:40px 0;">
                <tr><td align="center">
                  <table width="600" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                    <tr><td style="background:linear-gradient(135deg,#DC2626,#EF4444);padding:36px;text-align:center;">
                      <h1 style="color:#fff;margin:0;font-size:26px;font-weight:800;">Mawalni</h1>
                      <p style="color:rgba(255,255,255,0.9);margin:6px 0 0;font-size:13px;">⚠️ Alerte de retard de paiement</p>
                    </td></tr>
                    <tr><td style="padding:40px 48px;">
                      <h2 style="color:#0F172A;margin:0 0 12px;font-size:20px;">Bonjour, %s</h2>
                      <p style="color:#64748B;font-size:15px;line-height:1.7;margin:0 0 24px;">
                        Votre échéance <strong>#%d</strong> du prêt <strong>MWL-%06d</strong> était due le
                        <strong style="color:#DC2626;">%s</strong> et n'a pas encore été réglée.
                        Une pénalité de retard a été appliquée.
                      </p>
                      <table width="100%%" cellpadding="0" cellspacing="0"
                             style="background:#FEF2F2;border:1px solid #FECACA;border-radius:10px;margin-bottom:28px;">
                        <tr><td style="padding:20px 24px;">
                          <table width="100%%">
                            <tr>
                              <td style="color:#64748B;font-size:13px;">Montant de base</td>
                              <td style="text-align:right;font-size:15px;font-weight:600;color:#374151;">%s TND</td>
                            </tr>
                            <tr>
                              <td style="color:#DC2626;font-size:13px;padding-top:8px;">Pénalité de retard (1.25%%)</td>
                              <td style="text-align:right;font-size:15px;font-weight:700;color:#DC2626;padding-top:8px;">+ %s TND</td>
                            </tr>
                            <tr>
                              <td colspan="2"><hr style="border:none;border-top:1px solid #FECACA;margin:12px 0;"/></td>
                            </tr>
                            <tr>
                              <td style="color:#0F172A;font-size:14px;font-weight:700;">Total à payer</td>
                              <td style="text-align:right;font-size:22px;font-weight:800;color:#DC2626;">%s TND</td>
                            </tr>
                          </table>
                        </td></tr>
                      </table>
                      <table width="100%%" cellpadding="0" cellspacing="0">
                        <tr><td align="center" style="padding-bottom:24px;">
                          <a href="%s" style="background:linear-gradient(135deg,#DC2626,#EF4444);color:#fff;
                             text-decoration:none;padding:14px 40px;border-radius:50px;
                             font-size:15px;font-weight:700;display:inline-block;">
                            🚨 &nbsp;Régulariser maintenant
                          </a>
                        </td></tr>
                      </table>
                      <div style="background:#FEF2F2;border-left:4px solid #DC2626;border-radius:6px;padding:12px 16px;">
                        <p style="margin:0;color:#991B1B;font-size:13px;line-height:1.6;">
                          ⚠️ &nbsp;La pénalité augmente de <strong>1.25%%</strong> chaque mois de retard supplémentaire.
                          Réglez votre situation dès que possible pour éviter des frais supplémentaires.
                        </p>
                      </div>
                    </td></tr>
                    <tr><td style="padding:20px 48px;text-align:center;border-top:1px solid #E2E8F0;background:#F8FAFF;">
                      <p style="color:#94A3B8;font-size:12px;margin:0;">© 2026 Mawalni Microfinance S.A.</p>
                    </td></tr>
                  </table>
                </td></tr>
              </table>
            </body></html>
        """.formatted(userName, month, loanId, dueDate,
                String.format("%.2f", baseAmount).replace(".", ","),
                String.format("%.2f", penalty).replace(".", ","),
                String.format("%.2f", total).replace(".", ","),
                payUrl);

        sendHtmlEmail(toEmail,
                "🚨 Retard de paiement — Échéance #" + month + " — Pénalité appliquée",
                html);
    }

    // ─── Confirmation de paiement (depuis branche collègue) ──────────────────
    @Async
    public void sendPaymentConfirmationEmail(String toEmail, String userName,
                                             long loanId, int month,
                                             double amount, String paymentDate) {
        String planUrl = frontendUrl + "/client/microloans/" + loanId + "/plan";
        String html = """
            <!DOCTYPE html><html lang="en"><head><meta charset="UTF-8"/></head>
            <body style="margin:0;padding:0;background:#f4f6f9;font-family:'Segoe UI',Arial,sans-serif;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:40px 0;">
                <tr><td align="center">
                  <table width="600" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                    <tr><td style="background:linear-gradient(135deg,#2dce89,#26af74);padding:36px;text-align:center;">
                      <h1 style="color:#fff;margin:0;font-size:26px;font-weight:800;">Mawalni</h1>
                      <p style="color:rgba(255,255,255,0.85);margin:6px 0 0;font-size:13px;">✅ Payment Confirmed</p>
                    </td></tr>
                    <tr><td style="padding:40px 48px;">
                      <h2 style="color:#0F172A;margin:0 0 12px;font-size:20px;">Hello, %s 👋</h2>
                      <p style="color:#64748B;font-size:15px;line-height:1.7;margin:0 0 24px;">
                        Your payment for instalment <strong>#%d</strong> of loan <strong>MWL-%06d</strong>
                        has been successfully recorded on <strong>%s</strong>.
                      </p>
                      <table width="100%%" cellpadding="0" cellspacing="0"
                             style="background:#F0FDF4;border:1px solid #BBF7D0;border-radius:10px;margin-bottom:28px;">
                        <tr><td style="padding:20px 24px;">
                          <table width="100%%"><tr>
                            <td style="color:#64748B;font-size:13px;">Amount paid</td>
                            <td style="text-align:right;font-size:20px;font-weight:800;color:#16A34A;">%s TND</td>
                          </tr><tr>
                            <td style="color:#64748B;font-size:13px;padding-top:8px;">Payment date</td>
                            <td style="text-align:right;font-size:14px;font-weight:600;color:#0F172A;padding-top:8px;">%s</td>
                          </tr></table>
                        </td></tr>
                      </table>
                      <table width="100%%" cellpadding="0" cellspacing="0">
                        <tr><td align="center" style="padding-bottom:24px;">
                          <a href="%s" style="background:linear-gradient(135deg,#2dce89,#26af74);color:#fff;
                             text-decoration:none;padding:14px 40px;border-radius:50px;
                             font-size:15px;font-weight:700;display:inline-block;">
                            📋 &nbsp;View repayment plan
                          </a>
                        </td></tr>
                      </table>
                    </td></tr>
                    <tr><td style="padding:20px 48px;text-align:center;border-top:1px solid #E2E8F0;background:#F8FAFF;">
                      <p style="color:#94A3B8;font-size:12px;margin:0;">© 2026 Mawalni Microfinance S.A.</p>
                    </td></tr>
                  </table>
                </td></tr>
              </table>
            </body></html>
        """.formatted(userName, month, loanId, paymentDate,
                String.format("%.2f", amount).replace(".", ","), paymentDate, planUrl);

        sendHtmlEmail(toEmail,
                "✅ Payment confirmed — Instalment #" + month + " — Loan MWL-" + String.format("%06d", loanId),
                html);
    }

    // ─── Alerte expiration assurance (admin → client) ─────────────────────────
    @Async
    public void sendInsuranceExpiryAlertEmail(String toEmail, String userName,
                                              Long insuranceId, String type,
                                              String endDate, Double coverage) {
        String renewUrl = frontendUrl + "/client/insurances";
        String html = """
            <!DOCTYPE html><html lang="fr"><head><meta charset="UTF-8"/></head>
            <body style="margin:0;padding:0;background:#f4f6f9;font-family:'Segoe UI',Arial,sans-serif;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:40px 0;">
                <tr><td align="center">
                  <table width="600" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                    <tr><td style="background:linear-gradient(135deg,#7C3AED,#A78BFA);padding:36px;text-align:center;">
                      <h1 style="color:#fff;margin:0;font-size:26px;font-weight:800;">Mawalni</h1>
                      <p style="color:rgba(255,255,255,0.85);margin:6px 0 0;font-size:13px;">⚠️ Votre police d'assurance expire bientôt</p>
                    </td></tr>
                    <tr><td style="padding:40px 48px;">
                      <h2 style="color:#0F172A;margin:0 0 12px;font-size:20px;">Bonjour, %s 👋</h2>
                      <p style="color:#64748B;font-size:15px;line-height:1.7;margin:0 0 24px;">
                        Votre police d'assurance <strong>INS-%06d</strong> de type <strong>%s</strong>
                        expire le <strong style="color:#7C3AED;">%s</strong>.
                        Pensez à la renouveler pour maintenir votre couverture.
                      </p>
                      <table width="100%%" cellpadding="0" cellspacing="0"
                             style="background:#F5F3FF;border:1px solid #DDD6FE;border-radius:10px;margin-bottom:28px;">
                        <tr><td style="padding:20px 24px;">
                          <table width="100%%"><tr>
                            <td style="color:#64748B;font-size:13px;">Type de police</td>
                            <td style="text-align:right;font-size:15px;font-weight:700;color:#7C3AED;">%s</td>
                          </tr><tr>
                            <td style="color:#64748B;font-size:13px;padding-top:8px;">Couverture</td>
                            <td style="text-align:right;font-size:15px;font-weight:700;color:#0F172A;padding-top:8px;">%s TND</td>
                          </tr><tr>
                            <td style="color:#64748B;font-size:13px;padding-top:8px;">Date d'expiration</td>
                            <td style="text-align:right;font-size:14px;font-weight:600;color:#DC2626;padding-top:8px;">%s</td>
                          </tr></table>
                        </td></tr>
                      </table>
                      <table width="100%%" cellpadding="0" cellspacing="0">
                        <tr><td align="center" style="padding-bottom:24px;">
                          <a href="%s" style="background:linear-gradient(135deg,#7C3AED,#A78BFA);color:#fff;
                             text-decoration:none;padding:14px 40px;border-radius:50px;
                             font-size:15px;font-weight:700;display:inline-block;">
                            🔄 &nbsp;Renouveler ma police
                          </a>
                        </td></tr>
                      </table>
                    </td></tr>
                    <tr><td style="padding:20px 48px;text-align:center;border-top:1px solid #E2E8F0;background:#F8FAFF;">
                      <p style="color:#94A3B8;font-size:12px;margin:0;">© 2026 Mawalni Microfinance S.A.</p>
                    </td></tr>
                  </table>
                </td></tr>
              </table>
            </body></html>
        """.formatted(userName, insuranceId, type, endDate, type,
                String.format("%.2f", coverage).replace(".", ","), endDate, renewUrl);

        sendHtmlEmail(toEmail,
                "⚠️ Votre assurance INS-" + String.format("%06d", insuranceId) + " expire le " + endDate,
                html);
    }

    // ─── Renouvellement assurance approuvé (depuis branche collègue) ─────────
    @Async
    public void sendInsuranceRenewalApprovedEmail(String toEmail, String userName,
                                                  Long insuranceId, String type,
                                                  String newStartDate, String newEndDate,
                                                  long durationMonths, Double premium) {
        String insUrl = frontendUrl + "/client/insurances";
        String html = """
            <!DOCTYPE html><html lang="en"><head><meta charset="UTF-8"/></head>
            <body style="margin:0;padding:0;background:#f4f6f9;font-family:'Segoe UI',Arial,sans-serif;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:40px 0;">
                <tr><td align="center">
                  <table width="600" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                    <tr><td style="background:linear-gradient(135deg,#7C3AED,#A78BFA);padding:36px;text-align:center;">
                      <h1 style="color:#fff;margin:0;font-size:26px;font-weight:800;">Mawalni</h1>
                      <p style="color:rgba(255,255,255,0.85);margin:6px 0 0;font-size:13px;">🔄 Insurance Renewal Approved</p>
                    </td></tr>
                    <tr><td style="padding:40px 48px;">
                      <h2 style="color:#0F172A;margin:0 0 12px;font-size:20px;">Hello, %s 👋</h2>
                      <p style="color:#64748B;font-size:15px;line-height:1.7;margin:0 0 24px;">
                        Your insurance policy <strong>INS-%06d</strong> has been successfully renewed.
                        Your coverage continues without interruption.
                      </p>
                      <table width="100%%" cellpadding="0" cellspacing="0"
                             style="background:#F5F3FF;border:1px solid #DDD6FE;border-radius:10px;margin-bottom:28px;">
                        <tr><td style="padding:20px 24px;">
                          <table width="100%%">
                            <tr>
                              <td style="color:#64748B;font-size:13px;">Policy type</td>
                              <td style="text-align:right;font-size:15px;font-weight:700;color:#7C3AED;">%s</td>
                            </tr>
                            <tr>
                              <td style="color:#64748B;font-size:13px;padding-top:8px;">New start date</td>
                              <td style="text-align:right;font-size:14px;font-weight:600;color:#0F172A;padding-top:8px;">%s</td>
                            </tr>
                            <tr>
                              <td style="color:#64748B;font-size:13px;padding-top:8px;">New end date</td>
                              <td style="text-align:right;font-size:14px;font-weight:700;color:#7C3AED;padding-top:8px;">%s</td>
                            </tr>
                            <tr>
                              <td style="color:#64748B;font-size:13px;padding-top:8px;">Duration</td>
                              <td style="text-align:right;font-size:14px;font-weight:600;color:#0F172A;padding-top:8px;">%d months</td>
                            </tr>
                            <tr>
                              <td style="color:#64748B;font-size:13px;padding-top:8px;">Monthly premium</td>
                              <td style="text-align:right;font-size:15px;font-weight:700;color:#7C3AED;padding-top:8px;">%s TND</td>
                            </tr>
                          </table>
                        </td></tr>
                      </table>
                      <table width="100%%" cellpadding="0" cellspacing="0">
                        <tr><td align="center" style="padding-bottom:24px;">
                          <a href="%s" style="background:linear-gradient(135deg,#7C3AED,#A78BFA);color:#fff;
                             text-decoration:none;padding:14px 40px;border-radius:50px;
                             font-size:15px;font-weight:700;display:inline-block;">
                            🛡️ &nbsp;View my insurance
                          </a>
                        </td></tr>
                      </table>
                    </td></tr>
                    <tr><td style="padding:20px 48px;text-align:center;border-top:1px solid #E2E8F0;background:#F8FAFF;">
                      <p style="color:#94A3B8;font-size:12px;margin:0;">© 2026 Mawalni Microfinance S.A.</p>
                    </td></tr>
                  </table>
                </td></tr>
              </table>
            </body></html>
        """.formatted(userName, insuranceId, type, newStartDate, newEndDate, durationMonths,
                String.format("%.2f", premium).replace(".", ","), insUrl);

        sendHtmlEmail(toEmail,
                "🔄 Insurance INS-" + String.format("%06d", insuranceId) + " renewed — " + newStartDate + " → " + newEndDate,
                html);
    }

    // ─── Rappel renouvellement assurance (depuis branche collègue) ───────────
    @Async
    public void sendInsuranceRenewalReminderEmail(String toEmail, String userName,
                                                  Long insuranceId, String type,
                                                  String endDate, Double coverage,
                                                  int daysLeft) {
        String renewUrl = frontendUrl + "/client/insurances";
        String urgency  = daysLeft == 1 ? "tomorrow" : "in " + daysLeft + " day(s)";
        String html = """
            <!DOCTYPE html><html lang="en"><head><meta charset="UTF-8"/></head>
            <body style="margin:0;padding:0;background:#f4f6f9;font-family:'Segoe UI',Arial,sans-serif;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:40px 0;">
                <tr><td align="center">
                  <table width="600" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                    <tr><td style="background:linear-gradient(135deg,#7C3AED,#A78BFA);padding:36px;text-align:center;">
                      <h1 style="color:#fff;margin:0;font-size:26px;font-weight:800;">Mawalni</h1>
                      <p style="color:rgba(255,255,255,0.85);margin:6px 0 0;font-size:13px;">Insurance Renewal Reminder</p>
                    </td></tr>
                    <tr><td style="padding:40px 48px;">
                      <h2 style="color:#0F172A;margin:0 0 12px;font-size:20px;">Hello, %s 👋</h2>
                      <p style="color:#64748B;font-size:15px;line-height:1.7;margin:0 0 24px;">
                        Your insurance policy <strong>INS-%06d</strong> of type <strong>%s</strong>
                        expires <strong style="color:#7C3AED;">%s</strong> (on <strong>%s</strong>).
                        Renew it now to keep your loan protected.
                      </p>
                      <table width="100%%" cellpadding="0" cellspacing="0"
                             style="background:#F5F3FF;border:1px solid #DDD6FE;border-radius:10px;margin-bottom:28px;">
                        <tr><td style="padding:20px 24px;">
                          <table width="100%%">
                            <tr>
                              <td style="color:#64748B;font-size:13px;">Policy type</td>
                              <td style="text-align:right;font-size:15px;font-weight:700;color:#7C3AED;">%s</td>
                            </tr>
                            <tr>
                              <td style="color:#64748B;font-size:13px;padding-top:8px;">Coverage amount</td>
                              <td style="text-align:right;font-size:15px;font-weight:700;color:#0F172A;padding-top:8px;">%s TND</td>
                            </tr>
                            <tr>
                              <td style="color:#64748B;font-size:13px;padding-top:8px;">Expiry date</td>
                              <td style="text-align:right;font-size:14px;font-weight:600;color:#DC2626;padding-top:8px;">%s</td>
                            </tr>
                            <tr>
                              <td style="color:#64748B;font-size:13px;padding-top:8px;">Days remaining</td>
                              <td style="text-align:right;font-size:14px;font-weight:700;color:#7C3AED;padding-top:8px;">%d days</td>
                            </tr>
                          </table>
                        </td></tr>
                      </table>
                      <table width="100%%" cellpadding="0" cellspacing="0">
                        <tr><td align="center" style="padding-bottom:24px;">
                          <a href="%s" style="background:linear-gradient(135deg,#7C3AED,#A78BFA);color:#fff;
                             text-decoration:none;padding:14px 40px;border-radius:50px;
                             font-size:15px;font-weight:700;display:inline-block;">
                            🔄 &nbsp;Renew my policy
                          </a>
                        </td></tr>
                      </table>
                      <div style="background:#FFFBEB;border-left:4px solid #F59E0B;border-radius:6px;padding:12px 16px;">
                        <p style="margin:0;color:#92400E;font-size:13px;line-height:1.6;">
                          ⚠️ &nbsp;If your policy expires without renewal, your loan will no longer be covered.
                          Request renewal directly from your insurance dashboard.
                        </p>
                      </div>
                    </td></tr>
                    <tr><td style="padding:20px 48px;text-align:center;border-top:1px solid #E2E8F0;background:#F8FAFF;">
                      <p style="color:#94A3B8;font-size:12px;margin:0;">© 2026 Mawalni Microfinance S.A.</p>
                    </td></tr>
                  </table>
                </td></tr>
              </table>
            </body></html>
        """.formatted(userName, insuranceId, type, urgency, endDate,
                type, String.format("%.2f", coverage).replace(".", ","),
                endDate, daysLeft, renewUrl);

        sendHtmlEmail(toEmail,
                "🔄 Renew your insurance INS-" + String.format("%06d", insuranceId) + " — expires in " + daysLeft + " days",
                html);
    }

    // ─── Envoi générique ─────────────────────────────────────────────────────
    private void sendHtmlEmail(String to, String subject, String html) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail, "Mawalni");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
            log.info("Email sent to: {}", to);
        } catch (MessagingException | java.io.UnsupportedEncodingException e) {
            log.error("Error sending email to {}: {}", to, e.getMessage());
        }
    }

    // ─── Template : activation ────────────────────────────────────────────────
    private String buildActivationHtml(String userName, String link) {
        return """
            <!DOCTYPE html><html lang="en"><head><meta charset="UTF-8"/></head>
            <body style="margin:0;padding:0;background:#f4f6f9;font-family:'Segoe UI',Arial,sans-serif;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:40px 0;">
                <tr><td align="center">
                  <table width="600" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                    <tr><td style="background:linear-gradient(135deg,#5e72e4,#825ee4);padding:40px;text-align:center;">
                      <h1 style="color:#fff;margin:0;font-size:28px;">Mawalni</h1>
                      <p style="color:rgba(255,255,255,0.85);margin:8px 0 0;font-size:14px;">Microfinance Platform</p>
                    </td></tr>
                    <tr><td style="padding:48px;">
                      <h2 style="color:#2d3748;margin:0 0 16px;">Hello, %s!</h2>
                      <p style="color:#718096;font-size:15px;line-height:1.7;">
                        Thank you for registering on Mawalni. Click below to activate your account.
                      </p>
                      <table width="100%%" cellpadding="0" cellspacing="0">
                        <tr><td align="center" style="padding:24px 0;">
                          <a href="%s" style="background:linear-gradient(135deg,#5e72e4,#825ee4);color:#fff;
                             text-decoration:none;padding:16px 48px;border-radius:50px;font-size:16px;font-weight:600;">
                            &#10003; &nbsp;Activate my account
                          </a>
                        </td></tr>
                      </table>
                      <div style="background:#fff8e1;border-left:4px solid #ffc107;border-radius:6px;padding:14px 18px;">
                        <p style="margin:0;color:#856404;font-size:13px;">
                          &#9200; &nbsp;This link is valid for <strong>24 hours</strong>.
                        </p>
                      </div>
                    </td></tr>
                    <tr><td style="padding:24px 48px;text-align:center;border-top:1px solid #e2e8f0;">
                      <p style="color:#a0aec0;font-size:12px;margin:0;">
                        If you did not create an account, please ignore this email.<br/>
                        &copy; 2024 Mawalni
                      </p>
                    </td></tr>
                  </table>
                </td></tr>
              </table>
            </body></html>
        """.formatted(userName, link);
    }

    // ─── Template : reset password ────────────────────────────────────────────
    private String buildResetPasswordHtml(String userName, String link) {
        return """
            <!DOCTYPE html><html lang="en"><head><meta charset="UTF-8"/></head>
            <body style="margin:0;padding:0;background:#f4f6f9;font-family:'Segoe UI',Arial,sans-serif;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:40px 0;">
                <tr><td align="center">
                  <table width="600" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                    <tr><td style="background:linear-gradient(135deg,#f5365c,#f56036);padding:40px;text-align:center;">
                      <h1 style="color:#fff;margin:0;font-size:28px;">Mawalni</h1>
                      <p style="color:rgba(255,255,255,0.85);margin:8px 0 0;font-size:14px;">Password Reset</p>
                    </td></tr>
                    <tr><td style="padding:48px;">
                      <h2 style="color:#2d3748;margin:0 0 16px;">Hello, %s!</h2>
                      <p style="color:#718096;font-size:15px;line-height:1.7;">
                        You requested a password reset. Click below to set a new password.
                      </p>
                      <table width="100%%" cellpadding="0" cellspacing="0">
                        <tr><td align="center" style="padding:24px 0;">
                          <a href="%s" style="background:linear-gradient(135deg,#f5365c,#f56036);color:#fff;
                             text-decoration:none;padding:16px 48px;border-radius:50px;font-size:16px;font-weight:600;">
                            &#128274; &nbsp;Reset my password
                          </a>
                        </td></tr>
                      </table>
                      <div style="background:#fff8e1;border-left:4px solid #ffc107;border-radius:6px;padding:14px 18px;">
                        <p style="margin:0;color:#856404;font-size:13px;">
                          &#9200; &nbsp;This link expires in <strong>1 hour</strong>.
                        </p>
                      </div>
                    </td></tr>
                    <tr><td style="padding:24px 48px;text-align:center;border-top:1px solid #e2e8f0;">
                      <p style="color:#a0aec0;font-size:12px;margin:0;">
                        If you did not request this, please ignore this email.<br/>
                        &copy; 2024 Mawalni
                      </p>
                    </td></tr>
                  </table>
                </td></tr>
              </table>
            </body></html>
        """.formatted(userName, link);
    }

    // ─── Template : bienvenue avec identifiants ────────────────────────────────
    private String buildWelcomeCredentialsHtml(String userName, String email,
                                               String password, String role) {
        String loginUrl = frontendUrl + "/auth/login";
        String roleLabel = switch (role != null ? role : "") {
            case "Admin"   -> "Administrator";
            case "Clients" -> "Client";
            case "Partner" -> "Partner";
            case "Expert"  -> "Expert";
            default        -> role != null ? role : "User";
        };

        return """
            <!DOCTYPE html>
            <html lang="en">
            <head><meta charset="UTF-8"/><meta name="viewport" content="width=device-width,initial-scale=1.0"/></head>
            <body style="margin:0;padding:0;background:#f4f6f9;font-family:'Segoe UI',Arial,sans-serif;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:40px 0;">
                <tr><td align="center">
                  <table width="600" cellpadding="0" cellspacing="0"
                         style="background:#ffffff;border-radius:12px;overflow:hidden;
                                box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                    <tr>
                      <td style="background:linear-gradient(135deg,#2dce89,#2dcec1);
                                 padding:40px;text-align:center;">
                        <h1 style="color:#ffffff;margin:0;font-size:28px;font-weight:700;">Mawalni</h1>
                        <p style="color:rgba(255,255,255,0.9);margin:8px 0 0;font-size:14px;">Microfinance Platform</p>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:48px 48px 32px;">
                        <h2 style="color:#2d3748;margin:0 0 8px;font-size:22px;">Welcome, %s! &#127881;</h2>
                        <p style="color:#718096;font-size:15px;line-height:1.7;margin:0 0 28px;">
                          Your account has been created by an administrator.
                          Here are your login credentials — please keep them safe.
                        </p>
                        <table width="100%%" cellpadding="0" cellspacing="0"
                               style="background:#f8fafc;border:1px solid #e2e8f0;
                                      border-radius:10px;margin-bottom:28px;">
                          <tr>
                            <td style="padding:24px 28px;">
                              <p style="margin:0 0 6px;color:#a0aec0;font-size:11px;
                                        text-transform:uppercase;letter-spacing:1px;font-weight:600;">Role</p>
                              <p style="margin:0 0 20px;color:#2d3748;font-size:15px;font-weight:600;">%s</p>
                              <p style="margin:0 0 6px;color:#a0aec0;font-size:11px;
                                        text-transform:uppercase;letter-spacing:1px;font-weight:600;">Email address</p>
                              <p style="margin:0 0 20px;color:#2d3748;font-size:16px;font-weight:600;">%s</p>
                              <p style="margin:0 0 6px;color:#a0aec0;font-size:11px;
                                        text-transform:uppercase;letter-spacing:1px;font-weight:600;">Temporary password</p>
                              <p style="margin:0;background:#2d3748;color:#68d391;
                                        font-family:'Courier New',monospace;font-size:20px;
                                        font-weight:700;letter-spacing:3px;padding:12px 16px;
                                        border-radius:6px;display:inline-block;">%s</p>
                            </td>
                          </tr>
                        </table>
                        <table width="100%%" cellpadding="0" cellspacing="0">
                          <tr>
                            <td align="center" style="padding-bottom:28px;">
                              <a href="%s"
                                 style="display:inline-block;
                                        background:linear-gradient(135deg,#2dce89,#2dcec1);
                                        color:#ffffff;text-decoration:none;
                                        padding:16px 48px;border-radius:50px;
                                        font-size:16px;font-weight:600;">
                                &#128274; &nbsp;Sign in to my account
                              </a>
                            </td>
                          </tr>
                        </table>
                        <div style="background:#fff5f5;border-left:4px solid #fc8181;
                                    border-radius:6px;padding:14px 18px;margin-bottom:24px;">
                          <p style="margin:0;color:#c53030;font-size:13px;line-height:1.6;">
                            &#9888; &nbsp;<strong>Security notice:</strong>
                            Please change your password immediately after your first sign in.
                            Never share your credentials with anyone.
                          </p>
                        </div>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:20px 48px;text-align:center;border-top:1px solid #e2e8f0;background:#f8fafc;">
                        <p style="color:#a0aec0;font-size:12px;margin:0;">
                          &copy; 2024 Mawalni &mdash; All rights reserved.
                        </p>
                      </td>
                    </tr>
                  </table>
                </td></tr>
              </table>
            </body></html>
        """.formatted(userName, roleLabel, email, password, loginUrl);
    }




    @Async
    public void sendCommentDeletedEmail(String toEmail, String userName,
                                        String blogTitle, String reason) {
        String html = """
        <body style="font-family:Arial,sans-serif;background:#f4f6f9;padding:40px;">
          <div style="max-width:600px;margin:auto;background:#fff;border-radius:12px;overflow:hidden;">
            <div style="background:linear-gradient(135deg,#f5365c,#f56036);padding:30px;text-align:center;">
              <h1 style="color:#fff;margin:0;">Mawalni</h1>
            </div>
            <div style="padding:40px;">
              <h2 style="color:#2d3748;">Bonjour, %s!</h2>
              <p style="color:#718096;">Votre commentaire sur le blog <strong>"%s"</strong> a été supprimé.</p>
              <div style="background:#fff5f5;border-left:4px solid #fc8181;padding:14px;border-radius:6px;">
                <strong style="color:#c53030;">Raison : %s</strong>
              </div>
              <p style="color:#718096;margin-top:20px;">Merci de respecter les règles de la communauté MAWALNI.</p>
            </div>
          </div>
        </body>
    """.formatted(userName, blogTitle, reason);
        sendHtmlEmail(toEmail, "Votre commentaire a été supprimé - MAWALNI", html);
    }





}