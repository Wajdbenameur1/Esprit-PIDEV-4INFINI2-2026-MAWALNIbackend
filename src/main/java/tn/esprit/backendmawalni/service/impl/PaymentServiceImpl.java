package tn.esprit.backendmawalni.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.PaymentDTO;
import tn.esprit.backendmawalni.entities.Payment;
import tn.esprit.backendmawalni.entities.enums.PaymentStatus;
import tn.esprit.backendmawalni.repository.CommandRepository;
import tn.esprit.backendmawalni.repository.PaymentRepository;
import tn.esprit.backendmawalni.service.IPaymentService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements IPaymentService {

    private final PaymentRepository paymentRepository;
    private final CommandRepository commandRepository;

    // ─── Mapping Entity → DTO ────────────────────────────────────────────────
    private PaymentDTO toDTO(Payment p) {
        return PaymentDTO.builder()
                .paymentId(p.getPaymentId())
                .amount(p.getAmount())
                .currency(p.getCurrency())
                .transactionId(p.getTransactionId())
                .feeProvider(p.getFeeProvider())
                .tax(p.getTax())
                .status(p.getStatus() != null ? p.getStatus().name() : null)
                .createdAt(p.getCreatedAt())
                .commandId(p.getCommand() != null ? p.getCommand().getCommandId() : null)
                .build();
    }

    // ─── Mapping DTO → Entity ────────────────────────────────────────────────
    private Payment toEntity(PaymentDTO dto) {
        Payment p = new Payment();
        p.setAmount(dto.getAmount());
        p.setCurrency(dto.getCurrency() != null ? dto.getCurrency() : "TND");
        p.setTransactionId(dto.getTransactionId());
        p.setFeeProvider(dto.getFeeProvider());
        p.setTax(dto.getTax());
        if (dto.getStatus() != null) {
            p.setStatus(PaymentStatus.valueOf(dto.getStatus()));
        } else {
            p.setStatus(PaymentStatus.PENDING);
        }
        if (dto.getCommandId() != null) {
            p.setCommand(commandRepository.findById(dto.getCommandId())
                    .orElseThrow(() -> new RuntimeException("Command not found: " + dto.getCommandId())));
        }
        return p;
    }

    @Override
    public PaymentDTO createPayment(PaymentDTO dto) {
        log.info("Création d'un paiement pour commandId: {}", dto.getCommandId());
        Payment entity = toEntity(dto);
        entity.setCreatedAt(LocalDateTime.now());
        Payment saved = paymentRepository.save(entity);
        log.info("Paiement créé, ID: {}", saved.getPaymentId());
        return toDTO(saved);
    }

    @Override
    public PaymentDTO getPaymentById(Long id) {
        return toDTO(paymentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Payment not found: " + id)));
    }

    @Override
    public List<PaymentDTO> getAllPayments() {
        return paymentRepository.findAll().stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public PaymentDTO getPaymentByCommandId(Long commandId) {
        return toDTO(paymentRepository.findByCommandId(commandId)
                .orElseThrow(() -> new RuntimeException("Payment not found for command: " + commandId)));
    }

    @Override
    public PaymentDTO getPaymentByTransactionId(String transactionId) {
        return toDTO(paymentRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new RuntimeException("Payment not found for transaction: " + transactionId)));
    }

    @Override
    public List<PaymentDTO> getPaymentsByStatus(PaymentStatus status) {
        return paymentRepository.findByStatus(status).stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public PaymentDTO updatePayment(Long id, PaymentDTO dto) {
        Payment existing = paymentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Payment not found: " + id));

        if (dto.getAmount()        != null) existing.setAmount(dto.getAmount());
        if (dto.getStatus()        != null) existing.setStatus(PaymentStatus.valueOf(dto.getStatus()));
        if (dto.getTransactionId() != null) existing.setTransactionId(dto.getTransactionId());
        if (dto.getFeeProvider()   != null) existing.setFeeProvider(dto.getFeeProvider());
        if (dto.getTax()           != null) existing.setTax(dto.getTax());

        return toDTO(paymentRepository.save(existing));
    }

    @Override
    public PaymentDTO updatePaymentStatus(Long id, PaymentStatus status) {
        Payment p = paymentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Payment not found: " + id));
        p.setStatus(status);
        return toDTO(paymentRepository.save(p));
    }

    @Override
    public void deletePayment(Long id) {
        Payment p = paymentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Payment not found: " + id));
        paymentRepository.delete(p);
        log.info("Paiement supprimé, ID: {}", id);
    }
}