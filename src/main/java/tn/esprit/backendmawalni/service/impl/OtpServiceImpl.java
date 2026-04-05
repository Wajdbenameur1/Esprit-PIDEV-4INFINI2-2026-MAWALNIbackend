package tn.esprit.backendmawalni.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.service.IOtpService;
import tn.esprit.backendmawalni.service.IWhatsAppService;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class OtpServiceImpl implements IOtpService {

    private final IWhatsAppService whatsAppService;

    // ConcurrentHashMap en attendant Redis
    private final Map<String, String> otpStore = new ConcurrentHashMap<>();

    @Override
    public String generateOtp(String accountNumber) {
        String code = String.format("%06d", new Random().nextInt(999999));
        otpStore.put(accountNumber, code);
        return code;
    }

    // Génère + envoie sur WhatsApp
    public String generateAndSend(String accountNumber, String phoneNumber) {
        String code = generateOtp(accountNumber);
        whatsAppService.sendOtp(phoneNumber, code);
        log.info("OTP généré et envoyé sur WhatsApp pour {}", accountNumber);
        return code;
    }

    @Override
    public boolean verifyOtp(String accountNumber, String code) {
        String stored = otpStore.get(accountNumber);
        if (stored != null && stored.equals(code)) {
            otpStore.remove(accountNumber); // usage unique
            log.info("OTP validé pour {}", accountNumber);
            return true;
        }
        log.warn("OTP invalide pour {}", accountNumber);
        return false;
    }
}