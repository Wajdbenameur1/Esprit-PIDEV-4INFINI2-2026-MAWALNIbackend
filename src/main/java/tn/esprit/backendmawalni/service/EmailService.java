// src/main/java/tn/esprit/backendmawalni/service/EmailService.java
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

                    <!-- Header -->
                    <tr>
                      <td style="background:linear-gradient(135deg,#2dce89,#2dcec1);
                                 padding:40px;text-align:center;">
                        <h1 style="color:#ffffff;margin:0;font-size:28px;font-weight:700;">
                          Mawalni
                        </h1>
                        <p style="color:rgba(255,255,255,0.9);margin:8px 0 0;font-size:14px;">
                          Microfinance Platform
                        </p>
                      </td>
                    </tr>

                    <!-- Body -->
                    <tr>
                      <td style="padding:48px 48px 32px;">

                        <h2 style="color:#2d3748;margin:0 0 8px;font-size:22px;">
                          Welcome, %s! &#127881;
                        </h2>
                        <p style="color:#718096;font-size:15px;line-height:1.7;margin:0 0 28px;">
                          Your account has been created by an administrator.
                          Here are your login credentials — please keep them safe.
                        </p>

                        <!-- Credentials box -->
                        <table width="100%%" cellpadding="0" cellspacing="0"
                               style="background:#f8fafc;border:1px solid #e2e8f0;
                                      border-radius:10px;margin-bottom:28px;">
                          <tr>
                            <td style="padding:24px 28px;">
                              <p style="margin:0 0 6px;color:#a0aec0;font-size:11px;
                                        text-transform:uppercase;letter-spacing:1px;font-weight:600;">
                                Role
                              </p>
                              <p style="margin:0 0 20px;color:#2d3748;font-size:15px;font-weight:600;">
                                %s
                              </p>

                              <p style="margin:0 0 6px;color:#a0aec0;font-size:11px;
                                        text-transform:uppercase;letter-spacing:1px;font-weight:600;">
                                Email address
                              </p>
                              <p style="margin:0 0 20px;color:#2d3748;font-size:16px;font-weight:600;">
                                %s
                              </p>

                              <p style="margin:0 0 6px;color:#a0aec0;font-size:11px;
                                        text-transform:uppercase;letter-spacing:1px;font-weight:600;">
                                Temporary password
                              </p>
                              <p style="margin:0;background:#2d3748;color:#68d391;
                                        font-family:'Courier New',monospace;font-size:20px;
                                        font-weight:700;letter-spacing:3px;padding:12px 16px;
                                        border-radius:6px;display:inline-block;">
                                %s
                              </p>
                            </td>
                          </tr>
                        </table>

                        <!-- CTA button -->
                        <table width="100%%" cellpadding="0" cellspacing="0">
                          <tr>
                            <td align="center" style="padding-bottom:28px;">
                              <a href="%s"
                                 style="display:inline-block;
                                        background:linear-gradient(135deg,#2dce89,#2dcec1);
                                        color:#ffffff;text-decoration:none;
                                        padding:16px 48px;border-radius:50px;
                                        font-size:16px;font-weight:600;
                                        box-shadow:0 4px 15px rgba(45,206,137,0.4);">
                                &#128274; &nbsp;Sign in to my account
                              </a>
                            </td>
                          </tr>
                        </table>

                        <!-- Security warning -->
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

                    <!-- Footer -->
                    <tr>
                      <td style="padding:20px 48px;text-align:center;
                                 border-top:1px solid #e2e8f0;background:#f8fafc;">
                        <p style="color:#a0aec0;font-size:12px;margin:0;line-height:1.6;">
                          This email was sent automatically. Do not reply.<br/>
                          &copy; 2024 Mawalni &mdash; All rights reserved.
                        </p>
                      </td>
                    </tr>

                  </table>
                </td></tr>
              </table>
            </body>
            </html>
        """.formatted(userName, roleLabel, email, password, loginUrl);
    }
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
                      <p style="color:rgba(255,255,255,0.9);margin:8px 0 0;font-size:14px;">
                        Password Updated
                      </p>
                    </td></tr>
                    <tr><td style="padding:48px 48px 32px;">
                      <h2 style="color:#2d3748;margin:0 0 16px;">Hello, %s!</h2>
                      <p style="color:#718096;font-size:15px;line-height:1.7;margin:0 0 24px;">
                        An administrator has updated your account password.
                        Here are your new credentials:
                      </p>
                      <table width="100%%" cellpadding="0" cellspacing="0"
                             style="background:#f8fafc;border:1px solid #e2e8f0;
                                    border-radius:10px;margin-bottom:28px;">
                        <tr><td style="padding:24px 28px;">
                          <p style="margin:0 0 6px;color:#a0aec0;font-size:11px;
                                    text-transform:uppercase;letter-spacing:1px;font-weight:600;">
                            Email address
                          </p>
                          <p style="margin:0 0 20px;color:#2d3748;font-size:16px;font-weight:600;">
                            %s
                          </p>
                          <p style="margin:0 0 6px;color:#a0aec0;font-size:11px;
                                    text-transform:uppercase;letter-spacing:1px;font-weight:600;">
                            New password
                          </p>
                          <p style="margin:0;background:#2d3748;color:#68d391;
                                    font-family:'Courier New',monospace;font-size:20px;
                                    font-weight:700;letter-spacing:3px;padding:12px 16px;
                                    border-radius:6px;display:inline-block;">
                            %s
                          </p>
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

        sendHtmlEmail(toEmail, "Your Mawalni password has been updated", html);}
}
