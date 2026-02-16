package tn.esprit.backendmawalni.services;

import tn.esprit.backendmawalni.entities.Payment;
import tn.esprit.backendmawalni.entities.enums.PaymentStatus;  // ✅ IMPORTANT
import java.util.List;

public interface IPaymentService {

    // CREATE
    Payment createPayment(Payment payment);

    // READ
    Payment getPaymentById(Long id);
    List<Payment> getAllPayments();
    Payment getPaymentByCommandId(Long commandId);
    Payment getPaymentByTransactionId(String transactionId);
    List<Payment> getPaymentsByStatus(PaymentStatus status);  // ✅ PaymentStatus, PAS String

    // UPDATE
    Payment updatePayment(Long id, Payment payment);
    Payment updatePaymentStatus(Long id, PaymentStatus status);  // ✅ PaymentStatus, PAS String

    // DELETE
    void deletePayment(Long id);
}