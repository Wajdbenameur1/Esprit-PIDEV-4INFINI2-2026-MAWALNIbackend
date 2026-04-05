package tn.esprit.backendmawalni.service.impl;

import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.service.IOtpService;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OtpServiceImpl implements IOtpService {

    // En production → remplacer par Redis avec TTL de 5 minutes
    private final Map<String, String> otpStore = new ConcurrentHashMap<>();

    @Override
    public String generateOtp(String accountNumber) {
        String code = String.format("%06d", new Random().nextInt(999999));
        otpStore.put(accountNumber, code);
        return code;
    }

    @Override
    public boolean verifyOtp(String accountNumber, String code) {
        String stored = otpStore.get(accountNumber);
        if (stored != null && stored.equals(code)) {
            otpStore.remove(accountNumber);
            return true;
        }
        return false;
    }
}