package tn.esprit.backendmawalni.service.impl;

import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.dto.OfferResponseDTO;
import tn.esprit.backendmawalni.dto.ProductRequestDTO;
import tn.esprit.backendmawalni.entities.OfferResponse;
import tn.esprit.backendmawalni.entities.PartnerEntreprise;
import tn.esprit.backendmawalni.entities.ProductRequest;
import tn.esprit.backendmawalni.entities.enums.DeliveryType;
import tn.esprit.backendmawalni.entities.enums.RequestStatus;
import tn.esprit.backendmawalni.repository.OfferResponseRepository;
import tn.esprit.backendmawalni.repository.PartnerEntrepriseRepository;
import tn.esprit.backendmawalni.repository.ProductRequestRepository;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.IProductRequestService;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductRequestServiceImpl implements IProductRequestService {

    private final ProductRequestRepository  requestRepository;
    private final OfferResponseRepository   offerRepository;
    private final UserRepository            userRepository;
    private final PartnerEntrepriseRepository partnerRepository;

    // ── Mapping ───────────────────────────────────────────────────────────────
    private ProductRequestDTO toDTO(ProductRequest r) {
        List<OfferResponseDTO> offers = offerRepository
                .findByProductRequestRequestId(r.getRequestId())
                .stream().map(this::toOfferDTO).collect(Collectors.toList());

        return ProductRequestDTO.builder()
                .requestId(r.getRequestId())
                .productName(r.getProductName())
                .description(r.getDescription())
                .quantity(r.getQuantity())
                .sector(r.getSector())
                .status(r.getStatus() != null ? r.getStatus().name() : null)
                .deliveryType(r.getDeliveryType() != null ? r.getDeliveryType().name() : null)
                .relayPointName(r.getRelayPointName())
                .relayPointAddress(r.getRelayPointAddress())
                .createdAt(r.getCreatedAt())
                .clientUserId(r.getClient() != null ? r.getClient().getUserId() : null)
                .clientName(r.getClient() != null ? r.getClient().getName() : null)
                .selectedOfferId(r.getSelectedOfferId())
                .offers(offers)
                .build();
    }

    private OfferResponseDTO toOfferDTO(OfferResponse o) {
        return OfferResponseDTO.builder()
                .offerId(o.getOfferId())
                .proposedPrice(o.getProposedPrice())
                .estimatedDeliveryDate(o.getEstimatedDeliveryDate())
                .notes(o.getNotes())
                .selected(o.isSelected())
                .createdAt(o.getCreatedAt())
                .requestId(o.getProductRequest() != null ? o.getProductRequest().getRequestId() : null)
                .partnerEntrepriseId(o.getPartnerEntreprise() != null ? o.getPartnerEntreprise().getPartnerEntrepriseId() : null)
                .partnerName(o.getPartnerEntreprise() != null ? o.getPartnerEntreprise().getIdentification() : null)
                .partnerSector(o.getPartnerEntreprise() != null ? o.getPartnerEntreprise().getSector() : null)
                .build();
    }

    // ── Client : créer une demande ────────────────────────────────────────────
    @Override
    @Transactional
    public ProductRequestDTO createRequest(ProductRequestDTO dto) {
        ProductRequest req = new ProductRequest();
        req.setProductName(dto.getProductName());
        req.setDescription(dto.getDescription());
        req.setQuantity(dto.getQuantity());
        req.setSector(dto.getSector());
        // deliveryType auto-calculé dans @PrePersist

        if (dto.getClientUserId() != null) {
            req.setClient(userRepository.findById(dto.getClientUserId())
                    .orElseThrow(() -> new RuntimeException("User not found: " + dto.getClientUserId())));
        }

        ProductRequest saved = requestRepository.save(req);
        log.info("Demande produit créée ID={} par userId={}", saved.getRequestId(), dto.getClientUserId());
        return toDTO(saved);
    }

    @Override
    public List<ProductRequestDTO> getRequestsByClient(Long userId) {
        return requestRepository.findByClientUserId(userId)
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public ProductRequestDTO getRequestById(Long id) {
        return toDTO(requestRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Request not found: " + id)));
    }

    // ── Client : choisir une offre ────────────────────────────────────────────
    @Override
    @Transactional
    public ProductRequestDTO selectOffer(Long requestId, Long offerId) {
        ProductRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found: " + requestId));

        OfferResponse offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new RuntimeException("Offer not found: " + offerId));

        if (!offer.getProductRequest().getRequestId().equals(requestId)) {
            throw new IllegalArgumentException("Cette offre n'appartient pas à cette demande.");
        }

        // Marquer l'offre sélectionnée
        offer.setSelected(true);
        offerRepository.save(offer);

        req.setSelectedOfferId(offerId);
        req.setStatus(RequestStatus.OFFER_SELECTED);
        return toDTO(requestRepository.save(req));
    }

    // ── Client : choisir point relais (si qty ≤ 10) ───────────────────────────
    @Override
    @Transactional
    public ProductRequestDTO chooseRelayPoint(Long requestId, String name, String address) {
        ProductRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found: " + requestId));

        if (req.getDeliveryType() != DeliveryType.RELAY_POINT) {
            throw new IllegalStateException("Cette demande est en livraison à domicile.");
        }
        req.setRelayPointName(name);
        req.setRelayPointAddress(address);
        return toDTO(requestRepository.save(req));
    }

    // ── Client : payer ────────────────────────────────────────────────────────
    @Override
    @Transactional
    public ProductRequestDTO markAsPaid(Long requestId) {
        ProductRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found: " + requestId));

        if (req.getStatus() != RequestStatus.DELIVERED) {
            throw new IllegalStateException("La commande doit être livrée avant le paiement.");
        }
        req.setStatus(RequestStatus.PAID);
        return toDTO(requestRepository.save(req));
    }

    // ── Partner : voir les demandes de son secteur ────────────────────────────
    @Override
    public List<ProductRequestDTO> getRequestsBySector(String sector) {
        return requestRepository.findBySectorAndStatusNot(sector, RequestStatus.CANCELLED)
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    // ── Partner : soumettre une offre ─────────────────────────────────────────
    @Override
    @Transactional
    public OfferResponseDTO submitOffer(Long requestId, OfferResponseDTO dto) {
        ProductRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found: " + requestId));

        if (req.getStatus() == RequestStatus.OFFER_SELECTED ||
            req.getStatus() == RequestStatus.DELIVERED ||
            req.getStatus() == RequestStatus.PAID ||
            req.getStatus() == RequestStatus.CANCELLED) {
            throw new IllegalStateException("Cette demande n'accepte plus d'offres.");
        }

        PartnerEntreprise partner = partnerRepository.findById(dto.getPartnerEntrepriseId())
                .orElseThrow(() -> new RuntimeException("Partner not found: " + dto.getPartnerEntrepriseId()));

        OfferResponse offer = new OfferResponse();
        offer.setProductRequest(req);
        offer.setPartnerEntreprise(partner);
        offer.setProposedPrice(dto.getProposedPrice());
        offer.setEstimatedDeliveryDate(dto.getEstimatedDeliveryDate());
        offer.setNotes(dto.getNotes());

        OfferResponse saved = offerRepository.save(offer);

        // Mettre à jour le statut de la demande
        if (req.getStatus() == RequestStatus.PENDING) {
            req.setStatus(RequestStatus.OFFERS_RECEIVED);
            requestRepository.save(req);
        }

        log.info("Offre soumise ID={} pour demande ID={}", saved.getOfferId(), requestId);
        return toOfferDTO(saved);
    }

    // ── Partner : marquer comme livré ─────────────────────────────────────────
    @Override
    @Transactional
    public ProductRequestDTO markAsDelivered(Long requestId) {
        ProductRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found: " + requestId));

        if (req.getStatus() != RequestStatus.OFFER_SELECTED) {
            throw new IllegalStateException("Une offre doit être sélectionnée avant la livraison.");
        }
        req.setStatus(RequestStatus.DELIVERED);
        return toDTO(requestRepository.save(req));
    }

    @Override
    public List<OfferResponseDTO> getOffersByPartner(Long partnerEntrepriseId) {
        return offerRepository.findByPartnerEntreprisePartnerEntrepriseId(partnerEntrepriseId)
                .stream().map(this::toOfferDTO).collect(Collectors.toList());
    }

    // ── Génération facture PDF ────────────────────────────────────────────────
    @Override
    public byte[] generateInvoice(Long requestId) {
        ProductRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found: " + requestId));

        if (req.getStatus() != RequestStatus.PAID) {
            throw new IllegalStateException("La facture n'est disponible qu'après paiement.");
        }

        // Récupérer l'offre sélectionnée
        OfferResponse selectedOffer = req.getSelectedOfferId() != null
                ? offerRepository.findById(req.getSelectedOfferId()).orElse(null) : null;

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfWriter   writer   = new PdfWriter(baos);
            PdfDocument pdf      = new PdfDocument(writer);
            Document    document = new Document(pdf);

            PdfFont bold    = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);

            // En-tête
            document.add(new Paragraph("MAWALNI")
                    .setFont(bold).setFontSize(22).setFontColor(new DeviceRgb(37, 99, 235)));
            document.add(new Paragraph("Marketplace Financière pour PMEs Tunisiennes")
                    .setFont(regular).setFontSize(10).setFontColor(new DeviceRgb(107, 114, 128)));
            document.add(new Paragraph("─────────────────────────────────────────────────────────────")
                    .setFont(regular).setFontSize(8).setFontColor(new DeviceRgb(209, 213, 219)));

            String invoiceNumber = String.format("DEM-2026-%04d", requestId);
            document.add(new Paragraph("FACTURE : " + invoiceNumber)
                    .setFont(bold).setFontSize(14).setFontColor(new DeviceRgb(17, 24, 39)));
            document.add(new Paragraph("Date : " +
                    (req.getCreatedAt() != null ? req.getCreatedAt().toLocalDate().toString() : "N/A"))
                    .setFont(regular).setFontSize(10));
            document.add(new Paragraph("Statut : PAYÉE ✓")
                    .setFont(bold).setFontSize(10).setFontColor(new DeviceRgb(22, 163, 74)));
            document.add(new Paragraph(" "));

            // Client
            document.add(new Paragraph("CLIENT")
                    .setFont(bold).setFontSize(11).setFontColor(new DeviceRgb(37, 99, 235)));
            if (req.getClient() != null) {
                document.add(new Paragraph("Nom : " + req.getClient().getName())
                        .setFont(regular).setFontSize(10));
            }
            document.add(new Paragraph(" "));

            // Détails demande
            document.add(new Paragraph("DÉTAILS DE LA DEMANDE")
                    .setFont(bold).setFontSize(11).setFontColor(new DeviceRgb(37, 99, 235)));
            document.add(new Paragraph("Produit : " + req.getProductName()).setFont(regular).setFontSize(10));
            document.add(new Paragraph("Description : " + req.getDescription()).setFont(regular).setFontSize(10));
            document.add(new Paragraph("Quantité : " + req.getQuantity()).setFont(regular).setFontSize(10));
            document.add(new Paragraph("Secteur : " + req.getSector()).setFont(regular).setFontSize(10));
            document.add(new Paragraph(" "));

            // Livraison
            document.add(new Paragraph("LIVRAISON")
                    .setFont(bold).setFontSize(11).setFontColor(new DeviceRgb(37, 99, 235)));
            if (req.getDeliveryType() == DeliveryType.HOME_DELIVERY) {
                document.add(new Paragraph("Mode : Livraison à domicile").setFont(regular).setFontSize(10));
            } else {
                document.add(new Paragraph("Mode : Point relais").setFont(regular).setFontSize(10));
                if (req.getRelayPointName() != null) {
                    document.add(new Paragraph("Point : " + req.getRelayPointName()).setFont(regular).setFontSize(10));
                    document.add(new Paragraph("Adresse : " + req.getRelayPointAddress()).setFont(regular).setFontSize(10));
                }
            }
            document.add(new Paragraph(" "));

            // Offre sélectionnée
            if (selectedOffer != null) {
                document.add(new Paragraph("OFFRE ACCEPTÉE")
                        .setFont(bold).setFontSize(11).setFontColor(new DeviceRgb(37, 99, 235)));
                document.add(new Paragraph("Partenaire : " +
                        (selectedOffer.getPartnerEntreprise() != null ? selectedOffer.getPartnerEntreprise().getIdentification() : "N/A"))
                        .setFont(regular).setFontSize(10));
                if (selectedOffer.getEstimatedDeliveryDate() != null) {
                    document.add(new Paragraph("Date de livraison : " + selectedOffer.getEstimatedDeliveryDate())
                            .setFont(regular).setFontSize(10));
                }
                document.add(new Paragraph(" "));

                // Tableau prix
                float[] colWidths = {300f, 180f};
                Table table = new Table(colWidths);
                table.setWidth(UnitValue.createPercentValue(100));
                table.addHeaderCell(new Cell().add(new Paragraph("Description").setFont(bold).setFontSize(10))
                        .setBackgroundColor(new DeviceRgb(239, 246, 255)).setPadding(8));
                table.addHeaderCell(new Cell().add(new Paragraph("Montant").setFont(bold).setFontSize(10))
                        .setBackgroundColor(new DeviceRgb(239, 246, 255)).setPadding(8));

                table.addCell(new Cell().add(new Paragraph(req.getProductName() + " × " + req.getQuantity())
                        .setFont(regular).setFontSize(10)).setPadding(8));
                table.addCell(new Cell().add(new Paragraph(
                        String.format("%.2f TND", selectedOffer.getProposedPrice()))
                        .setFont(regular).setFontSize(10)).setPadding(8));
                document.add(table);
                document.add(new Paragraph(" "));

                double ht  = selectedOffer.getProposedPrice().doubleValue();
                double tax = Math.round(ht * 0.07 * 100) / 100.0;
                double ttc = Math.round(ht * 1.07 * 100) / 100.0;

                document.add(new Paragraph("Montant HT : " + String.format("%.2f TND", ht)).setFont(regular).setFontSize(10));
                document.add(new Paragraph("TVA (7%) : " + String.format("%.2f TND", tax)).setFont(regular).setFontSize(10));
                document.add(new Paragraph("─────────────────────────────────────────────────────────────")
                        .setFont(regular).setFontSize(8).setFontColor(new DeviceRgb(209, 213, 219)));
                document.add(new Paragraph("TOTAL TTC : " + String.format("%.2f TND", ttc))
                        .setFont(bold).setFontSize(13).setFontColor(new DeviceRgb(37, 99, 235)));
            }

            document.add(new Paragraph(" "));
            document.add(new Paragraph("─────────────────────────────────────────────────────────────")
                    .setFont(regular).setFontSize(8).setFontColor(new DeviceRgb(209, 213, 219)));
            document.add(new Paragraph("Merci pour votre confiance — Mawalni © 2026")
                    .setFont(regular).setFontSize(9)
                    .setFontColor(new DeviceRgb(156, 163, 175))
                    .setTextAlignment(TextAlignment.CENTER));

            document.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Erreur génération facture : " + e.getMessage(), e);
        }
    }
}
