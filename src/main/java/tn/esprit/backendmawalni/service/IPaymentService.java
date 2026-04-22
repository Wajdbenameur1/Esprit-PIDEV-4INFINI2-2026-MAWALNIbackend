package tn.esprit.backendmawalni.service;

import tn.esprit.backendmawalni.dto.PaymentDTO;
import tn.esprit.backendmawalni.entities.enums.PaymentStatus;
import java.util.List;

public interface IPaymentService {

    PaymentDTO createPayment(PaymentDTO dto);
    PaymentDTO getPaymentById(Long id);
    List<PaymentDTO> getAllPayments();
    List<PaymentDTO> getPaymentsByPartner(Long partnerEntrepriseId);
    PaymentDTO getPaymentByCommandId(Long commandId);
    PaymentDTO getPaymentByTransactionId(String transactionId);
    List<PaymentDTO> getPaymentsByStatus(PaymentStatus status);
    PaymentDTO updatePayment(Long id, PaymentDTO dto);
    PaymentDTO updatePaymentStatus(Long id, PaymentStatus status);
    void deletePayment(Long id);
}