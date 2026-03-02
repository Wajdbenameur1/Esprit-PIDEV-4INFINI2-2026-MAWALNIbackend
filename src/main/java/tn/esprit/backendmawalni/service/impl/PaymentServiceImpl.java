package tn.esprit.backendmawalni.services.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.Payment;
import tn.esprit.backendmawalni.entities.enums.PaymentStatus;
import tn.esprit.backendmawalni.repositories.PaymentRepository;
import tn.esprit.backendmawalni.services.IPaymentService;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements IPaymentService {

    private final PaymentRepository paymentRepository;

    @Override
    public Payment createPayment(Payment payment) {
        log.info("Création d'un nouveau paiement (par carte)");
        payment.setCreatedAt(LocalDateTime.now());

        if (payment.getStatus() == null) {
            payment.setStatus(PaymentStatus.PENDING);
        }
        if (payment.getCurrency() == null || payment.getCurrency().isEmpty()) {
            payment.setCurrency("TND");
        }

        Payment savedPayment = paymentRepository.save(payment);
        log.info("Paiement créé avec succès, ID: {}", savedPayment.getPaymentId());
        return savedPayment;
    }

    @Override
    public Payment getPaymentById(Long id) {
        log.info("Récupération du paiement avec ID: {}", id);
        return paymentRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("Paiement non trouvé avec l'ID: {}", id);
                    return new RuntimeException("Payment not found with id: " + id);
                });
    }

    @Override
    public List<Payment> getAllPayments() {
        log.info("Récupération de tous les paiements");
        List<Payment> payments = paymentRepository.findAll();
        log.info("Nombre de paiements trouvés: {}", payments.size());
        return payments;
    }

    @Override
    public Payment getPaymentByCommandId(Long commandId) {
        log.info("Récupération du paiement pour la commande ID: {}", commandId);
        return paymentRepository.findByCommandId(commandId)
                .orElseThrow(() -> {
                    log.error("Paiement non trouvé pour la commande ID: {}", commandId);
                    return new RuntimeException("Payment not found for command id: " + commandId);
                });
    }

    @Override
    public Payment getPaymentByTransactionId(String transactionId) {
        log.info("Récupération du paiement avec transaction ID: {}", transactionId);
        return paymentRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> {
                    log.error("Paiement non trouvé avec transaction ID: {}", transactionId);
                    return new RuntimeException("Payment not found with transaction id: " + transactionId);
                });
    }

    @Override
    public List<Payment> getPaymentsByStatus(PaymentStatus status) {
        log.info("Récupération des paiements avec le statut: {}", status);
        List<Payment> payments = paymentRepository.findByStatus(status);
        log.info("Nombre de paiements trouvés: {}", payments.size());
        return payments;
    }

    @Override
    public Payment updatePayment(Long id, Payment payment) {
        log.info("Mise à jour du paiement avec ID: {}", id);
        Payment existingPayment = getPaymentById(id);

        if (payment.getAmount() != null) {
            existingPayment.setAmount(payment.getAmount());
        }
        if (payment.getStatus() != null) {
            existingPayment.setStatus(payment.getStatus());
        }
        if (payment.getTransactionId() != null) {
            existingPayment.setTransactionId(payment.getTransactionId());
        }
        if (payment.getFeeProvider() != null) {
            existingPayment.setFeeProvider(payment.getFeeProvider());
        }
        if (payment.getTax() != null) {
            existingPayment.setTax(payment.getTax());
        }

        Payment updatedPayment = paymentRepository.save(existingPayment);
        log.info("Paiement mis à jour avec succès, ID: {}", updatedPayment.getPaymentId());
        return updatedPayment;
    }

    @Override
    public Payment updatePaymentStatus(Long id, PaymentStatus status) {
        log.info("Mise à jour du statut du paiement {} à: {}", id, status);
        Payment payment = getPaymentById(id);
        payment.setStatus(status);
        Payment updatedPayment = paymentRepository.save(payment);
        log.info("Statut du paiement mis à jour avec succès");
        return updatedPayment;
    }

    @Override
    public void deletePayment(Long id) {
        log.info("Suppression du paiement avec ID: {}", id);
        Payment payment = getPaymentById(id);
        paymentRepository.delete(payment);
        log.info("Paiement supprimé avec succès, ID: {}", id);
    }
}