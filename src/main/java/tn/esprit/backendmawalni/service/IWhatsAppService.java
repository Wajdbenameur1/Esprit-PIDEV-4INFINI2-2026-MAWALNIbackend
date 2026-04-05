package tn.esprit.backendmawalni.service;

public interface IWhatsAppService {
    void sendOtp(String localPhoneNumber, String otpCode);
}
