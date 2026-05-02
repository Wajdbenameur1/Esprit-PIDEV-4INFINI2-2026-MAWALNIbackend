package tn.esprit.backendmawalni.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.dto.PaymentDTO;
import tn.esprit.backendmawalni.entities.AccountTransaction;
import tn.esprit.backendmawalni.entities.Payment;
import tn.esprit.backendmawalni.entities.SupplierCard;
import tn.esprit.backendmawalni.entities.enums.PaymentStatus;
import tn.esprit.backendmawalni.entities.enums.TransactionType;
import tn.esprit.backendmawalni.repository.AccountTransactionRepository;
import tn.esprit.backendmawalni.repository.CommandRepository;
import tn.esprit.backendmawalni.repository.PaymentRepository;
import tn.esprit.backendmawalni.repository.SupplierCardRepository;
import tn.esprit.backendmawalni.service.IPaymentService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements IPaymentService {

    private final PaymentRepository          paymentRepository;
    private final CommandRepository          commandRepository;
    private final SupplierCardRepository     supplierCardRepository;
    private final AccountTransactionRepository transactionRepository;

    // ─── Mapping Entity → DTO ────────────────────────────────────────────────
    private PaymentDTO toDTO(Payment p) {
        // totalAmount = HT + TVA (19%)
        double ht  = parseOrZero(p.getAmount());
        double tax = parseOrZero(p.getTax());
        String totalAmount = String.format(java.util.Locale.US, "%.2f", ht + tax);

        // Masquer le numéro de carte : afficher seulement les 4 derniers chiffres
        String cardNumber = null;
        if (p.getSupplierCard() != null && p.getSupplierCard().getCardNumber() != null) {
            String num = p.getSupplierCard().getCardNumber();
            cardNumber = "**** **** **** " + num.substring(Math.max(0, num.length() - 4));
        }

        return PaymentDTO.builder()
                .paymentId(p.getPaymentId())
                .amount(p.getAmount())
                .currency(p.getCurrency())
                .transactionId(p.getTransactionId())
                .feeProvider(p.getFeeProvider())
                .tax(p.getTax())
                .status(p.getStatus() != null ? p.getStatus().name() : null)
                .createdAt(p.getCreatedAt())
                .commandId(p.getCommand()      != null ? p.getCommand().getCommandId()           : null)
                .supplierCardId(p.getSupplierCard() != null ? p.getSupplierCard().getSupplierCardId() : null)
                .cardNumber(cardNumber)
                .totalAmount(totalAmount)
                .build();
    }

    // ── Calcul total ──────────────────────────────────────────────────────────
    private String calcTotal(String amount, String tax, String feeProvider) {
        double total = parseOrZero(amount)
                + parseOrZero(tax)
                + parseOrZero(feeProvider);
        return String.format("%.2f", total);
    }

    private double parseOrZero(String val) {
        if (val == null || val.isBlank()) return 0.0;
        try { return Double.parseDouble(val); }
        catch (NumberFormatException e) { return 0.0; }
    }

    private String emptyToNull(String val) {
        return (val == null || val.isBlank()) ? null : val;
    }

    // ─── Création paiement ────────────────────────────────────────────────────
    @Override
    @Transactional
    public PaymentDTO createPayment(PaymentDTO dto) {
        log.info("Création paiement commandId={}, supplierCardId={}", dto.getCommandId(), dto.getSupplierCardId());

        // ── Vérification unicité ──────────────────────────────────────────────
        if (dto.getCommandId() != null) {
            paymentRepository.findByCommandId(dto.getCommandId()).ifPresent(existing -> {
                throw new RuntimeException("Un paiement existe déjà pour la commande: " + dto.getCommandId());
            });
        }

        // ── Vérification que la commande est confirmée par le partner ─────────
        if (dto.getCommandId() != null) {
            tn.esprit.backendmawalni.entities.Command command = commandRepository.findById(dto.getCommandId())
                    .orElseThrow(() -> new RuntimeException("Commande introuvable: " + dto.getCommandId()));
            if (command.getStatus() != tn.esprit.backendmawalni.entities.enums.CommandStatus.CONFIRMED) {
                throw new RuntimeException("COMMAND_NOT_CONFIRMED");
            }
        }

        // ── Résolution SupplierCard (obligatoire) ─────────────────────────────
        if (dto.getSupplierCardId() == null) {
            throw new RuntimeException("La carte fournisseur est obligatoire pour effectuer un paiement.");
        }
        SupplierCard card = supplierCardRepository.findById(dto.getSupplierCardId())
                .orElseThrow(() -> new RuntimeException("Carte introuvable: " + dto.getSupplierCardId()));

        // ── Vérification carte active ─────────────────────────────────────────
        if (card.getStatus() == null || !card.getStatus().name().equals("ACTIVE")) {
            throw new RuntimeException("La carte n'est pas active (statut: " + card.getStatus() + ").");
        }

        // ── Génération automatique de la taxe (7% TVA) ────────────────────────
        double baseAmount = parseOrZero(dto.getAmount());
        double taxAmount  = Math.round(baseAmount * 0.07 * 100.0) / 100.0;
        String taxStr     = String.format(java.util.Locale.US, "%.2f", taxAmount);
        double ttcAmount  = Math.round((baseAmount + taxAmount) * 100.0) / 100.0;
        BigDecimal ttc    = BigDecimal.valueOf(ttcAmount);

        // ── Vérification solde suffisant (sur le TTC) ─────────────────────────
        if (card.getBalance().compareTo(ttc) < 0) {
            throw new RuntimeException(
                    "Solde insuffisant sur la carte. Solde disponible: " + card.getBalance() + " TND, "
                            + "montant TTC requis: " + ttc + " TND."
            );
        }

        // ── Déduction du solde TTC de la carte ────────────────────────────────
        card.setBalance(card.getBalance().subtract(ttc));
        SupplierCard savedCard = supplierCardRepository.save(card);
        log.info("Solde carte {} débité de {} TND (TTC). Nouveau solde: {}", savedCard.getCardNumber(), ttc, savedCard.getBalance());

        // ── Création de l'entité paiement ─────────────────────────────────────
        Payment entity = new Payment();
        entity.setAmount(dto.getAmount());
        entity.setCurrency(dto.getCurrency() != null ? dto.getCurrency() : "TND");
        entity.setTransactionId(dto.getTransactionId());
        entity.setFeeProvider(emptyToNull(dto.getFeeProvider()));
        entity.setTax(taxStr);   // taxe auto 19%
        entity.setStatus(PaymentStatus.SUCCESS);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setSupplierCard(savedCard);

        if (dto.getCommandId() != null) {
            entity.setCommand(commandRepository.findById(dto.getCommandId())
                    .orElseThrow(() -> new RuntimeException("Command not found: " + dto.getCommandId())));
        }

        Payment saved = paymentRepository.save(entity);
        log.info("Paiement créé ID={}", saved.getPaymentId());

        // ── Créer une AccountTransaction de type PURCHASE ─────────────────────
        try {
            AccountTransaction tx = new AccountTransaction();
            tx.setAmount(ttc);
            tx.setTransactionType(TransactionType.PURCHASE);
            tx.setTransactionDate(LocalDateTime.now());
            tx.setSupplierCard(savedCard);
            // Description : nom de la commande ou montant
            String desc = dto.getCommandId() != null
                    ? "Achat shop — commande #" + dto.getCommandId()
                    : "Achat shop — " + dto.getAmount() + " TND";
            tx.setDescription(desc);
            tx.setIsPartnerTransaction(false);
            transactionRepository.save(tx);
            log.info("AccountTransaction PURCHASE créée pour paiement ID={}", saved.getPaymentId());
        } catch (Exception e) {
            log.warn("Impossible de créer AccountTransaction pour paiement {}: {}", saved.getPaymentId(), e.getMessage());
        }

        // ── Mettre la commande en PAID ────────────────────────────────────────
        if (dto.getCommandId() != null) {
            commandRepository.findById(dto.getCommandId()).ifPresent(cmd -> {
                cmd.setStatus(tn.esprit.backendmawalni.entities.enums.CommandStatus.PAID);
                commandRepository.save(cmd);
                log.info("Commande {} passée en PAID", cmd.getCommandId());
            });
        }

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
    public List<PaymentDTO> getPaymentsByPartner(Long partnerEntrepriseId) {
        return paymentRepository.findByPartnerEntrepriseId(partnerEntrepriseId)
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public PaymentDTO getPaymentByCommandId(Long commandId) {
        return toDTO(paymentRepository.findByCommandId(commandId)
                .orElseThrow(() -> new RuntimeException("Payment not found for command: " + commandId)));
    }

    @Override
    public PaymentDTO getPaymentByTransactionId(String transactionId) {
        return toDTO(paymentRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new RuntimeException("Payment not found: " + transactionId)));
    }

    @Override
    public List<PaymentDTO> getPaymentsByStatus(PaymentStatus status) {
        return paymentRepository.findByStatus(status).stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public PaymentDTO updatePayment(Long id, PaymentDTO dto) {
        Payment existing = paymentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Payment not found: " + id));

        if (dto.getAmount()        != null) existing.setAmount(dto.getAmount());
        if (dto.getStatus()        != null) existing.setStatus(PaymentStatus.valueOf(dto.getStatus()));
        if (dto.getTransactionId() != null) existing.setTransactionId(dto.getTransactionId());
        if (dto.getFeeProvider()   != null) existing.setFeeProvider(emptyToNull(dto.getFeeProvider()));
        if (dto.getTax()           != null) existing.setTax(emptyToNull(dto.getTax()));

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
        log.info("Paiement supprimé ID={}", id);
    }
}