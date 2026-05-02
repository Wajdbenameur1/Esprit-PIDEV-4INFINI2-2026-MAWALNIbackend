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
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.dto.*;
import tn.esprit.backendmawalni.entities.CustomRequest;
import tn.esprit.backendmawalni.entities.PartnerEntreprise;
import tn.esprit.backendmawalni.entities.PartnerOffer;
import tn.esprit.backendmawalni.entities.RequestItem;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.*;
import tn.esprit.backendmawalni.repository.*;
import tn.esprit.backendmawalni.service.ICustomRequestService;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomRequestServiceImpl implements ICustomRequestService {

    private final CustomRequestRepository  requestRepository;
    private final PartnerOfferRepository   offerRepository;
    private final UserRepository           userRepository;
    private final ServiceRepository        serviceRepository;
    private final PartnerEntrepriseRepository partnerRepository;

    // ── Mapping ───────────────────────────────────────────────────────────────
    private CustomRequestDTO toDTO(CustomRequest r) {
        List<RequestItemDTO> items = r.getItems() == null ? List.of() :
                r.getItems().stream().map(i -> RequestItemDTO.builder()
                        .itemId(i.getItemId())
                        .serviceId(i.getService() != null ? i.getService().getServiceId() : null)
                        .serviceName(i.getService() != null ? i.getService().getNameService() : null)
                        .companyName(i.getService() != null && i.getService().getPartnerEntreprise() != null
                                ? i.getService().getPartnerEntreprise().getCompanyName() : null)
                        .quantity(i.getQuantity())
                        .unitPrice(i.getUnitPrice())
                        .build()).collect(Collectors.toList());

        List<PartnerOfferDTO> offers = offerRepository.findByCustomRequestRequestId(r.getRequestId())
                .stream().map(this::toOfferDTO).collect(Collectors.toList());

        int totalQty = items.stream().mapToInt(i -> i.getQuantity() != null ? i.getQuantity() : 0).sum();

        return CustomRequestDTO.builder()
                .requestId(r.getRequestId())
                .title(r.getTitle())
                .description(r.getDescription())
                .status(r.getStatus() != null ? r.getStatus().name() : null)
                .deliveryType(r.getDeliveryType() != null ? r.getDeliveryType().name() : null)
                .deliveryStatus(r.getDeliveryStatus() != null ? r.getDeliveryStatus().name() : null)
                .estimatedDeliveryDate(r.getEstimatedDeliveryDate())
                .deliveryNotes(r.getDeliveryNotes())
                .relayPointName(r.getRelayPointName())
                .relayPointAddress(r.getRelayPointAddress())
                .createdAt(r.getCreatedAt())
                .clientUserId(r.getClient() != null ? r.getClient().getUserId() : null)
                .clientName(r.getClient() != null ? r.getClient().getName() : null)
                .acceptedOfferId(r.getAcceptedOfferId())
                .totalQuantity(totalQty)
                .items(items)
                .offers(offers)
                .build();
    }

    private PartnerOfferDTO toOfferDTO(PartnerOffer o) {
        return PartnerOfferDTO.builder()
                .offerId(o.getOfferId())
                .totalPrice(o.getTotalPrice())
                .deliveryDays(o.getDeliveryDays())
                .notes(o.getNotes())
                .status(o.getStatus() != null ? o.getStatus().name() : null)
                .createdAt(o.getCreatedAt())
                .requestId(o.getCustomRequest() != null ? o.getCustomRequest().getRequestId() : null)
                .partnerEntrepriseId(o.getPartnerEntreprise() != null ? o.getPartnerEntreprise().getPartnerEntrepriseId() : null)
                .partnerName(o.getPartnerEntreprise() != null
                        ? (o.getPartnerEntreprise().getCompanyName() != null ? o.getPartnerEntreprise().getCompanyName() : o.getPartnerEntreprise().getIdentification())
                        : null)
                .partnerSector(o.getPartnerEntreprise() != null ? o.getPartnerEntreprise().getSector() : null)
                .build();
    }

    // ── Client : créer une demande ────────────────────────────────────────────
    @Override
    @Transactional
    public CustomRequestDTO createRequest(CustomRequestDTO dto) {
        CustomRequest req = new CustomRequest();
        req.setTitle(dto.getTitle());
        req.setDescription(dto.getDescription());

        if (dto.getClientUserId() != null) {
            req.setClient(userRepository.findById(dto.getClientUserId())
                    .orElseThrow(() -> new RuntimeException("User not found: " + dto.getClientUserId())));
        }

        // Sauvegarder d'abord pour avoir l'ID
        CustomRequest saved = requestRepository.save(req);

        // Ajouter les items
        if (dto.getItems() != null) {
            List<RequestItem> items = dto.getItems().stream().map(itemDTO -> {
                RequestItem item = new RequestItem();
                item.setCustomRequest(saved);
                item.setQuantity(itemDTO.getQuantity());
                tn.esprit.backendmawalni.entities.Service svc = serviceRepository.findById(itemDTO.getServiceId())
                        .orElseThrow(() -> new RuntimeException("Service not found: " + itemDTO.getServiceId()));
                item.setService(svc);
                item.setUnitPrice(svc.getPrice());
                return item;
            }).collect(Collectors.toList());
            saved.setItems(items);
        }

        // Calculer type de livraison
        int totalQty = saved.getItems() == null ? 0 :
                saved.getItems().stream().mapToInt(i -> i.getQuantity() != null ? i.getQuantity() : 0).sum();
        saved.setDeliveryType(totalQty >= 10 ? DeliveryType.HOME_DELIVERY : DeliveryType.RELAY_POINT);

        CustomRequest result = requestRepository.save(saved);
        log.info("CustomRequest créée ID={}", result.getRequestId());
        return toDTO(result);
    }

    @Override
    public List<CustomRequestDTO> getByClient(Long userId) {
        return requestRepository.findByClientUserId(userId).stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public CustomRequestDTO getById(Long id) {
        return toDTO(requestRepository.findById(id).orElseThrow(() -> new RuntimeException("Request not found: " + id)));
    }

    // ── Client : accepter une offre ───────────────────────────────────────────
    @Override
    @Transactional
    public CustomRequestDTO acceptOffer(Long requestId, Long offerId) {
        CustomRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found: " + requestId));

        PartnerOffer accepted = offerRepository.findById(offerId)
                .orElseThrow(() -> new RuntimeException("Offer not found: " + offerId));

        // Accepter l'offre choisie, rejeter les autres
        offerRepository.findByCustomRequestRequestId(requestId).forEach(o -> {
            o.setStatus(o.getOfferId().equals(offerId) ? OfferStatus.ACCEPTED : OfferStatus.REJECTED);
            offerRepository.save(o);
        });

        req.setAcceptedOfferId(offerId);
        req.setStatus(CustomRequestStatus.OFFER_ACCEPTED);
        return toDTO(requestRepository.save(req));
    }

    // ── Client : payer et démarrer la livraison ───────────────────────────────
    @Override
    @Transactional
    public CustomRequestDTO payAndStartDelivery(Long requestId) {
        CustomRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found: " + requestId));

        if (req.getStatus() != CustomRequestStatus.OFFER_ACCEPTED) {
            throw new IllegalStateException("Une offre doit être acceptée avant le paiement.");
        }

        req.setStatus(CustomRequestStatus.DELIVERING);
        req.setDeliveryStatus(DeliveryStatus.PREPARING);
        req.setDeliveryStartedAt(LocalDateTime.now());

        // Date estimée selon délai de l'offre acceptée
        if (req.getAcceptedOfferId() != null) {
            offerRepository.findById(req.getAcceptedOfferId()).ifPresent(offer -> {
                int days = offer.getDeliveryDays() != null ? offer.getDeliveryDays() : 5;
                req.setEstimatedDeliveryDate(LocalDate.now().plusDays(days));
            });
        }

        CustomRequest saved = requestRepository.save(req);
        return toDTO(saved);
    }

    // ── Client : choisir point relais ─────────────────────────────────────────
    @Override
    @Transactional
    public CustomRequestDTO chooseRelayPoint(Long requestId, String name, String address) {
        CustomRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found: " + requestId));
        if (req.getDeliveryType() != DeliveryType.RELAY_POINT) {
            throw new IllegalStateException("Cette demande est en livraison à domicile.");
        }
        req.setRelayPointName(name);
        req.setRelayPointAddress(address);
        return toDTO(requestRepository.save(req));
    }

    @Override
    public List<RelayPointDTO> getRelayPoints() {
        return List.of(
                new RelayPointDTO("Mawalni Point - Tunis Centre",  "Av. Habib Bourguiba, Tunis"),
                new RelayPointDTO("Mawalni Point - La Marsa",      "Rue du Marché, La Marsa"),
                new RelayPointDTO("Mawalni Point - Ariana",        "Centre Commercial Ariana"),
                new RelayPointDTO("Mawalni Point - Ben Arous",     "Av. de Carthage, Ben Arous"),
                new RelayPointDTO("Mawalni Point - Sfax",          "Av. Farhat Hached, Sfax")
        );
    }

    // ── Partner : voir les demandes ───────────────────────────────────────────
    @Override
    public List<CustomRequestDTO> getByPartner(Long partnerEntrepriseId) {
        PartnerEntreprise partner = partnerRepository.findById(partnerEntrepriseId)
                .orElseThrow(() -> new RuntimeException("Partner not found: " + partnerEntrepriseId));

        String sector = partner.getSector() != null ? partner.getSector().trim() : "";

        // Requête 1 : demandes IN_PROGRESS dont la catégorie correspond au secteur
        List<CustomRequest> bySector = requestRepository.findInProgressBySector(sector);

        // Requête 2 : demandes où le partenaire a déjà soumis une offre (suivi)
        List<CustomRequest> byOffer = requestRepository.findByPartnerOffer(partnerEntrepriseId);

        // Fusionner sans doublons
        java.util.Map<Long, CustomRequest> merged = new java.util.LinkedHashMap<>();
        bySector.forEach(r -> merged.put(r.getRequestId(), r));
        byOffer.forEach(r -> merged.put(r.getRequestId(), r));

        log.info("[getByPartner] sector='{}', bySector={}, byOffer={}, total={}",
                sector, bySector.size(), byOffer.size(), merged.size());

        return merged.values().stream().map(this::toDTO).collect(Collectors.toList());
    }

    // ── Partner : soumettre une offre ─────────────────────────────────────────
    @Override
    @Transactional
    public PartnerOfferDTO submitOffer(Long requestId, PartnerOfferDTO dto) {
        CustomRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found: " + requestId));

        if (req.getStatus() != CustomRequestStatus.IN_PROGRESS) {
            throw new IllegalStateException("Cette demande n'accepte plus d'offres.");
        }

        // Une seule offre par partenaire
        offerRepository.findByCustomRequestRequestIdAndPartnerEntreprisePartnerEntrepriseId(requestId, dto.getPartnerEntrepriseId())
                .ifPresent(existing -> { throw new IllegalStateException("Vous avez déjà soumis une offre pour cette demande."); });

        PartnerEntreprise partner = partnerRepository.findById(dto.getPartnerEntrepriseId())
                .orElseThrow(() -> new RuntimeException("Partner not found: " + dto.getPartnerEntrepriseId()));

        PartnerOffer offer = new PartnerOffer();
        offer.setCustomRequest(req);
        offer.setPartnerEntreprise(partner);
        offer.setTotalPrice(dto.getTotalPrice());
        offer.setDeliveryDays(dto.getDeliveryDays());
        offer.setNotes(dto.getNotes());

        PartnerOffer saved = offerRepository.save(offer);
        return toOfferDTO(saved);
    }

    // ── Partner : forcer statut livraison ─────────────────────────────────────
    @Override
    @Transactional
    public CustomRequestDTO updateDeliveryStatus(Long requestId, String deliveryStatus, LocalDate estimatedDate, String notes) {
        CustomRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found: " + requestId));

        req.setDeliveryStatus(DeliveryStatus.valueOf(deliveryStatus));
        if (estimatedDate != null) req.setEstimatedDeliveryDate(estimatedDate);
        if (notes != null)         req.setDeliveryNotes(notes);

        if (DeliveryStatus.DELIVERED.name().equals(deliveryStatus)) {
            req.setStatus(CustomRequestStatus.DONE);
        }

        CustomRequest saved = requestRepository.save(req);
        return toDTO(saved);
    }

    // ── Scheduler : progression automatique livraison ────────────────────────
    @Scheduled(cron = "0 0 8 * * *")
    @Transactional
    public void autoProgressDelivery() {
        log.info("[SCHEDULER] Progression automatique des livraisons");
        requestRepository.findByStatus(CustomRequestStatus.DELIVERING).forEach(req -> {
            if (req.getDeliveryStartedAt() == null) return;
            long days = ChronoUnit.DAYS.between(req.getDeliveryStartedAt().toLocalDate(), LocalDate.now());
            DeliveryStatus current = req.getDeliveryStatus();
            DeliveryStatus next = null;

            if (current == DeliveryStatus.PREPARING && days >= 1)   next = DeliveryStatus.SHIPPED;
            else if (current == DeliveryStatus.SHIPPED && days >= 2) next = DeliveryStatus.IN_TRANSIT;
            else if (current == DeliveryStatus.IN_TRANSIT && days >= 3) {
                next = DeliveryStatus.DELIVERED;
                req.setStatus(CustomRequestStatus.DONE);
            }

            if (next != null) {
                req.setDeliveryStatus(next);
                requestRepository.save(req);
                log.info("[SCHEDULER] Demande {} : {} → {}", req.getRequestId(), current, next);
            }
        });
    }

    // ── Facture PDF ───────────────────────────────────────────────────────────
    @Override
    public byte[] generateInvoice(Long requestId) {
        CustomRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found: " + requestId));

        PartnerOffer accepted = req.getAcceptedOfferId() != null
                ? offerRepository.findById(req.getAcceptedOfferId()).orElse(null) : null;

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfWriter   writer   = new PdfWriter(baos);
            PdfDocument pdf      = new PdfDocument(writer);
            Document    document = new Document(pdf);
            document.setMargins(40, 50, 40, 50);

            PdfFont bold    = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);
            PdfFont italic  = PdfFontFactory.createFont(StandardFonts.HELVETICA_OBLIQUE);

            DeviceRgb primary   = new DeviceRgb(37, 99, 235);
            DeviceRgb dark      = new DeviceRgb(15, 23, 42);
            DeviceRgb gray      = new DeviceRgb(107, 114, 128);
            DeviceRgb lightGray = new DeviceRgb(243, 244, 246);
            DeviceRgb green     = new DeviceRgb(22, 163, 74);
            DeviceRgb white     = new DeviceRgb(255, 255, 255);
            DeviceRgb headerBg  = new DeviceRgb(30, 58, 138);

            // HEADER
            Table header = new Table(UnitValue.createPercentArray(new float[]{60, 40})).setWidth(UnitValue.createPercentValue(100));
            Cell logoCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER).setBackgroundColor(headerBg).setPadding(20);
            logoCell.add(new Paragraph("MAWALNI").setFont(bold).setFontSize(26).setFontColor(white));
            logoCell.add(new Paragraph("Marketplace Financiere pour PMEs Tunisiennes").setFont(regular).setFontSize(9).setFontColor(new DeviceRgb(147, 197, 253)));
            header.addCell(logoCell);
            Cell invoiceCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER).setBackgroundColor(primary).setPadding(20).setTextAlignment(TextAlignment.RIGHT);
            invoiceCell.add(new Paragraph("INVOICE").setFont(bold).setFontSize(20).setFontColor(white));
            invoiceCell.add(new Paragraph("No. CMD-2026-" + String.format("%04d", requestId)).setFont(bold).setFontSize(11).setFontColor(white));
            invoiceCell.add(new Paragraph("Date: " + (req.getCreatedAt() != null ? req.getCreatedAt().toLocalDate().toString() : "N/A")).setFont(regular).setFontSize(9).setFontColor(new DeviceRgb(191, 219, 254)));
            header.addCell(invoiceCell);
            document.add(header);

            // STATUT
            document.add(new Paragraph(" ").setMarginBottom(4));
            Table statusRow = new Table(UnitValue.createPercentArray(new float[]{70, 30})).setWidth(UnitValue.createPercentValue(100));
            statusRow.addCell(new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
            Cell statusCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER).setBackgroundColor(new DeviceRgb(220, 252, 231)).setPadding(8).setTextAlignment(TextAlignment.CENTER);
            statusCell.add(new Paragraph("PAID").setFont(bold).setFontSize(11).setFontColor(green));
            statusRow.addCell(statusCell);
            document.add(statusRow);
            document.add(new Paragraph(" ").setMarginBottom(6));

            // INFOS
            Table infoTable = new Table(UnitValue.createPercentArray(new float[]{50, 50})).setWidth(UnitValue.createPercentValue(100));
            Cell fromCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER).setBackgroundColor(lightGray).setPadding(14);
            fromCell.add(new Paragraph("FROM").setFont(bold).setFontSize(8).setFontColor(gray));
            fromCell.add(new Paragraph("Mawalni Platform").setFont(bold).setFontSize(11).setFontColor(dark));
            if (accepted != null && accepted.getPartnerEntreprise() != null) {
                String pName = accepted.getPartnerEntreprise().getCompanyName() != null ? accepted.getPartnerEntreprise().getCompanyName() : accepted.getPartnerEntreprise().getIdentification();
                fromCell.add(new Paragraph(pName).setFont(regular).setFontSize(9).setFontColor(gray));
            }
            fromCell.add(new Paragraph("Tunisie").setFont(regular).setFontSize(9).setFontColor(gray));
            infoTable.addCell(fromCell);
            Cell toCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER).setBackgroundColor(new DeviceRgb(239, 246, 255)).setPadding(14);
            toCell.add(new Paragraph("BILLED TO").setFont(bold).setFontSize(8).setFontColor(gray));
            if (req.getClient() != null) {
                toCell.add(new Paragraph(req.getClient().getName()).setFont(bold).setFontSize(11).setFontColor(dark));
                if (req.getClient().getEmail() != null)
                    toCell.add(new Paragraph(req.getClient().getEmail()).setFont(regular).setFontSize(9).setFontColor(gray));
            }
            infoTable.addCell(toCell);
            document.add(infoTable);
            document.add(new Paragraph(" ").setMarginBottom(8));

            // LIVRAISON
            if (req.getDeliveryType() != null) {
                Table delivTable = new Table(new float[]{1f}).setWidth(UnitValue.createPercentValue(100));
                Cell delivCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER).setBackgroundColor(new DeviceRgb(254, 249, 195)).setPadding(10);
                String delivMode = req.getDeliveryType() == DeliveryType.HOME_DELIVERY ? "Home Delivery" : "Relay Point";
                String delivDetail = req.getRelayPointName() != null ? " - " + req.getRelayPointName() + " (" + req.getRelayPointAddress() + ")" : "";
                delivCell.add(new Paragraph("DELIVERY METHOD: " + delivMode + delivDetail).setFont(bold).setFontSize(9).setFontColor(new DeviceRgb(120, 53, 15)));
                if (req.getEstimatedDeliveryDate() != null)
                    delivCell.add(new Paragraph("Estimated date: " + req.getEstimatedDeliveryDate()).setFont(regular).setFontSize(9).setFontColor(new DeviceRgb(120, 53, 15)));
                delivTable.addCell(delivCell);
                document.add(delivTable);
                document.add(new Paragraph(" ").setMarginBottom(6));
            }

            // TABLEAU ARTICLES
            float[] cols = {220f, 60f, 100f, 100f};
            Table table = new Table(cols).setWidth(UnitValue.createPercentValue(100));
            for (String h : new String[]{"ITEM / SERVICE", "QTY", "UNIT PRICE (EXCL. TAX)", "TOTAL (EXCL. TAX)"}) {
                table.addHeaderCell(new Cell().add(new Paragraph(h).setFont(bold).setFontSize(9).setFontColor(white)).setBackgroundColor(headerBg).setPadding(10).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
            }
            boolean alt = false;
            if (req.getItems() != null) {
                for (RequestItem item : req.getItems()) {
                    DeviceRgb rowBg = alt ? lightGray : white;
                    String name  = item.getService() != null ? item.getService().getNameService() : "Service";
                    int    qty   = item.getQuantity() != null ? item.getQuantity() : 0;
                    double price = item.getUnitPrice() != null ? item.getUnitPrice().doubleValue() : 0;
                    double total = qty * price;
                    table.addCell(new Cell().add(new Paragraph(name).setFont(regular).setFontSize(10).setFontColor(dark)).setBackgroundColor(rowBg).setPadding(9).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
                    table.addCell(new Cell().add(new Paragraph(String.valueOf(qty)).setFont(regular).setFontSize(10).setFontColor(dark).setTextAlignment(TextAlignment.CENTER)).setBackgroundColor(rowBg).setPadding(9).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
                    table.addCell(new Cell().add(new Paragraph(String.format("%.2f TND", price)).setFont(regular).setFontSize(10).setFontColor(dark).setTextAlignment(TextAlignment.RIGHT)).setBackgroundColor(rowBg).setPadding(9).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
                    table.addCell(new Cell().add(new Paragraph(String.format("%.2f TND", total)).setFont(bold).setFontSize(10).setFontColor(dark).setTextAlignment(TextAlignment.RIGHT)).setBackgroundColor(rowBg).setPadding(9).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
                    alt = !alt;
                }
            }
            document.add(table);

            // TOTAUX
            if (accepted != null) {
                double amountHT = accepted.getTotalPrice() != null ? accepted.getTotalPrice().doubleValue() : 0;
                double tax      = Math.round(amountHT * 0.07 * 100) / 100.0;
                double ttc      = Math.round(amountHT * 1.07 * 100) / 100.0;
                Table totals = new Table(UnitValue.createPercentArray(new float[]{60, 40})).setWidth(UnitValue.createPercentValue(100));
                totals.addCell(new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
                Table totalsRight = new Table(UnitValue.createPercentArray(new float[]{60, 40})).setWidth(UnitValue.createPercentValue(100));
                totalsRight.addCell(new Cell().add(new Paragraph("Subtotal (excl. tax)").setFont(regular).setFontSize(10).setFontColor(dark)).setBackgroundColor(white).setPadding(8).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
                totalsRight.addCell(new Cell().add(new Paragraph(String.format("%.2f TND", amountHT)).setFont(regular).setFontSize(10).setFontColor(dark).setTextAlignment(TextAlignment.RIGHT)).setBackgroundColor(white).setPadding(8).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
                totalsRight.addCell(new Cell().add(new Paragraph("VAT (7%)").setFont(regular).setFontSize(10).setFontColor(gray)).setBackgroundColor(lightGray).setPadding(8).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
                totalsRight.addCell(new Cell().add(new Paragraph(String.format("%.2f TND", tax)).setFont(regular).setFontSize(10).setFontColor(gray).setTextAlignment(TextAlignment.RIGHT)).setBackgroundColor(lightGray).setPadding(8).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
                totalsRight.addCell(new Cell().add(new Paragraph("TOTAL INCL. TAX").setFont(bold).setFontSize(12).setFontColor(white)).setBackgroundColor(primary).setPadding(12).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
                totalsRight.addCell(new Cell().add(new Paragraph(String.format("%.2f TND", ttc)).setFont(bold).setFontSize(12).setFontColor(white).setTextAlignment(TextAlignment.RIGHT)).setBackgroundColor(primary).setPadding(12).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
                totals.addCell(new Cell().add(totalsRight).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
                document.add(totals);
            }

            // PIED DE PAGE
            document.add(new Paragraph(" ").setMarginTop(20));
            Table footer = new Table(new float[]{1f}).setWidth(UnitValue.createPercentValue(100));
            Cell footerCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER).setBackgroundColor(headerBg).setPadding(14).setTextAlignment(TextAlignment.CENTER);
            footerCell.add(new Paragraph("Thank you for your trust - Mawalni 2026").setFont(bold).setFontSize(10).setFontColor(white));
            footerCell.add(new Paragraph("This invoice is automatically generated and is legally binding.").setFont(italic).setFontSize(8).setFontColor(new DeviceRgb(147, 197, 253)));
            footer.addCell(footerCell);
            document.add(footer);

            document.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Invoice generation error: " + e.getMessage(), e);
        }
    }

}
