package tn.esprit.backendmawalni.service.impl;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.service.IWhatsAppService;

@Service
@Slf4j
public class WhatsAppServiceImpl implements IWhatsAppService {

    @Value("${twilio.account-sid}")
    private String accountSid;

    @Value("${twilio.auth-token}")
    private String authToken;

    @Value("${twilio.whatsapp-from}")
    private String fromNumber;

    @PostConstruct
    public void init() {
        Twilio.init(accountSid, authToken);
        log.info("✅ Twilio WhatsApp initialisé");
    }

    @Override
    public void sendOtp(String localPhoneNumber, String otpCode) {
        try {
            String whatsappTo = "whatsapp:+216" + localPhoneNumber;

            Message message = Message.creator(
                    new PhoneNumber(whatsappTo),
                    new PhoneNumber(fromNumber),
                    "━━━━━━━━━━━━━━━━━\n" +
                            "🏦 *MAWALNI*\n" +
                            "━━━━━━━━━━━━━━━━━\n\n" +
                            "🔐 Votre code de vérification :\n\n" +
                            "     *" + otpCode + "*\n\n" +
                            "⏱ Valable *5 minutes*\n" +
                            "🚫 Ne le partagez avec personne.\n\n" +
                            "━━━━━━━━━━━━━━━━━\n" +
                            "_Plateforme financière pour PME tunisiennes_"
            ).create();

            log.info("✅ WhatsApp envoyé → {} | SID: {}",
                    localPhoneNumber, message.getSid());

        } catch (Exception e) {
            log.error("❌ Erreur WhatsApp : {}", e.getMessage());
            log.info("[FALLBACK] OTP pour {} : {}", localPhoneNumber, otpCode);
        }
    }
}