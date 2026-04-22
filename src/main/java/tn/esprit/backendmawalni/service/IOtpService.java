package tn.esprit.backendmawalni.service;

public interface IOtpService {
    String generateOtp(String accountNumber);
    boolean verifyOtp(String accountNumber, String code);
    // IOtpService.java — ajoute cette méthode
    String generateAndSend(String accountNumber, String phoneNumber);
}