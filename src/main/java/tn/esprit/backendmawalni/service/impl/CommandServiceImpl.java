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
import tn.esprit.backendmawalni.dto.CommandDTO;
import tn.esprit.backendmawalni.dto.DiscountResponseDTO;
import tn.esprit.backendmawalni.dto.RelayPointDTO;
import tn.esprit.backendmawalni.dto.StockResponseDTO;
import tn.esprit.backendmawalni.entities.Command;
import tn.esprit.backendmawalni.entities.LineOrder;
import tn.esprit.backendmawalni.entities.enums.CommandStatus;
import tn.esprit.backendmawalni.entities.enums.DeliveryStatus;
import tn.esprit.backendmawalni.entities.enums.DeliveryType;
import tn.esprit.backendmawalni.repository.CommandRepository;
import tn.esprit.backendmawalni.repository.LineOrderRepository;
import tn.esprit.backendmawalni.repository.ServiceRepository;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.ICommandService;
import tn.esprit.backendmawalni.service.IServiceService;
import tn.esprit.backendmawalni.service.IStockAlertService;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CommandServiceImpl implements ICommandService {

    private final CommandRepository   commandRepository;
    private final UserRepository      userRepository;
    private final ServiceRepository   serviceRepository;
    private final LineOrderRepository lineOrderRepository;
    private final IServiceService     iServiceService;
    private final IStockAlertService  iStockAlertService;

    // ─── Mapping Entity → DTO ────────────────────────────────────────────────
    private CommandDTO toDTO(Command c) {
        return CommandDTO.builder()
                .commandId(c.getCommandId())
                .amount(c.getAmount())
                .status(c.getStatus() != null ? c.getStatus().name() : null)
                .createdAt(c.getCreatedAt())
                .userId(c.getUser()       != null ? c.getUser().getUserId()           : null)
                .serviceId(c.getService() != null ? c.getService().getServiceId()     : null)
                .userName(c.getUser()     != null ? c.getUser().getName()             : null)
                .serviceName(c.getService() != null ? c.getService().getNameService() : null)
                .discountApplied(c.isDiscountApplied())
                .discountOption(c.getDiscountOption())
                .originalTotal(c.getOriginalTotal())
                .deliveryStatus(c.getDeliveryStatus()   != null ? c.getDeliveryStatus().name()  : null)
                .deliveryType(c.getDeliveryType()       != null ? c.getDeliveryType().name()    : null)
                .estimatedDeliveryDate(c.getEstimatedDeliveryDate())
                .deliveryNotes(c.getDeliveryNotes())
                .relayPointName(c.getRelayPointName())
                .relayPointAddress(c.getRelayPointAddress())
                .build();
    }

    @Override
    public CommandDTO createCommand(CommandDTO dto) {
        log.info("Création d'une commande pour userId={}, serviceId={}", dto.getUserId(), dto.getServiceId());

        Command entity = new Command();
        entity.setCreatedAt(LocalDateTime.now());
        entity.setStatus(CommandStatus.PENDING);

        if (dto.getUserId() != null) {
            entity.setUser(userRepository.findById(dto.getUserId())
                    .orElseThrow(() -> new RuntimeException("User not found: " + dto.getUserId())));
        }
        if (dto.getServiceId() != null) {
            entity.setService(serviceRepository.findById(dto.getServiceId())
                    .orElseThrow(() -> new RuntimeException("Service not found: " + dto.getServiceId())));
        }
        entity.setAmount(dto.getAmount());

        Command saved = commandRepository.save(entity);
        log.info("Commande créée ID={}, montant={}", saved.getCommandId(), saved.getAmount());
        return toDTO(saved);
    }

    @Override
    public CommandDTO getCommandById(Long id) {
        return toDTO(commandRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Command not found: " + id)));
    }

    @Override
    public List<CommandDTO> getAllCommands() {
        return commandRepository.findAll().stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public List<CommandDTO> getCommandsByPartner(Long partnerEntrepriseId) {
        return commandRepository.findByPartnerEntrepriseId(partnerEntrepriseId)
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public CommandDTO updateCommand(Long id, CommandDTO dto) {
        Command existing = commandRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Command not found: " + id));

        if (dto.getAmount() != null) existing.setAmount(dto.getAmount());

        if (dto.getStatus() != null) {
            CommandStatus newStatus = CommandStatus.valueOf(dto.getStatus());

            if (newStatus == CommandStatus.CONFIRMED) {
                List<LineOrder> lines = lineOrderRepository.findByCommandCommandId(id);
                for (LineOrder line : lines) {
                    StockResponseDTO stock = iServiceService.getStock(line.getService().getServiceId());
                    if (stock.getStockRestant() < line.getQuantity()) {
                        throw new IllegalStateException(
                                "Stock insuffisant pour : " + stock.getServiceName()
                                + ". Disponible : " + stock.getStockRestant()
                                + ", demandé : " + line.getQuantity());
                    }
                }

                // ── Déterminer le type de livraison ───────────────────────────
                int totalQty = lines.stream().mapToInt(LineOrder::getQuantity).sum();
                if (totalQty > 10) {
                    existing.setDeliveryType(DeliveryType.HOME_DELIVERY);
                } else {
                    existing.setDeliveryType(DeliveryType.RELAY_POINT);
                }
                existing.setDeliveryStatus(DeliveryStatus.PREPARING);
                existing.setStatus(newStatus);

                Command saved = commandRepository.save(existing);

                // ── Alertes stock ─────────────────────────────────────────────
                for (LineOrder line : lines) {
                    StockResponseDTO stock = iServiceService.getStock(line.getService().getServiceId());
                    tn.esprit.backendmawalni.entities.PartnerEntreprise pe =
                            line.getService().getPartnerEntreprise();
                    if (pe != null) {
                        iStockAlertService.checkAndAlert(stock, pe.getPartnerEntrepriseId(),
                                pe.getIdentification());
                    }
                }
                return toDTO(saved);
            }

            existing.setStatus(newStatus);
        }

        return toDTO(commandRepository.save(existing));
    }

    @Override
    public void deleteCommand(Long id) {
        commandRepository.deleteById(id);
        log.info("Commande supprimée ID={}", id);
    }

    @Override
    public CommandDTO getDiscountInfo(Long id) {
        Command c = commandRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Command not found: " + id));
        CommandDTO dto = toDTO(c);
        double amount = parseOrZero(c.getAmount());
        if (amount > 200.0) {
            dto.setDiscountApplied(true);
            dto.setOriginalAmount(c.getAmount());
            dto.setDiscountPercentage(20);
        }
        return dto;
    }

    // ── Options de remise ─────────────────────────────────────────────────────
    @Override
    public List<DiscountResponseDTO> getDiscountOptions(Long commandId) {
        Command command = commandRepository.findById(commandId)
                .orElseThrow(() -> new RuntimeException("Command not found: " + commandId));

        double total = parseOrZero(command.getAmount());
        if (total <= 200.0) {
            throw new IllegalArgumentException("Le total doit dépasser 200 DT pour bénéficier d'une remise.");
        }

        List<DiscountResponseDTO> options = new ArrayList<>();

        double savedA      = Math.round(total * 0.20 * 100.0) / 100.0;
        double discountedA = Math.round((total - savedA) * 100.0) / 100.0;
        options.add(DiscountResponseDTO.builder()
                .option("A").originalTotal(total).discountedTotal(discountedA)
                .savedAmount(savedA).description("Réduction de 20% sur le montant total")
                .build());

        List<LineOrder> lines = lineOrderRepository.findByCommandCommandId(commandId);
        if (lines.size() >= 3) {
            LineOrder third = lines.stream()
                    .sorted(Comparator.comparing(LineOrder::getUnitPrice))
                    .collect(Collectors.toList()).get(2);
            double savedB     = Math.round(third.getUnitPrice().doubleValue() * 0.50 * 100.0) / 100.0;
            double discountedB = Math.round((total - savedB) * 100.0) / 100.0;
            String itemName   = third.getService() != null ? third.getService().getNameService() : "article";
            options.add(DiscountResponseDTO.builder()
                    .option("B").originalTotal(total).discountedTotal(discountedB)
                    .savedAmount(savedB).description("Réduction de 50% sur le 3ème article le moins cher : " + itemName)
                    .build());
        } else {
            options.add(DiscountResponseDTO.builder()
                    .option("B").originalTotal(total).discountedTotal(total).savedAmount(0)
                    .description("Option B non disponible (nécessite au moins 3 articles)")
                    .build());
        }
        return options;
    }

    // ── Application remise ────────────────────────────────────────────────────
    @Override
    @Transactional
    public CommandDTO applyDiscount(Long commandId, String option) {
        Command command = commandRepository.findById(commandId)
                .orElseThrow(() -> new RuntimeException("Command not found: " + commandId));
        if (command.isDiscountApplied()) throw new IllegalStateException("Remise déjà appliquée.");
        double total = parseOrZero(command.getAmount());
        if (total <= 200.0) throw new IllegalArgumentException("Total doit dépasser 200 DT.");

        double newTotal;
        if ("A".equalsIgnoreCase(option)) {
            newTotal = Math.round(total * 0.80 * 100.0) / 100.0;
        } else if ("B".equalsIgnoreCase(option)) {
            List<LineOrder> lines = lineOrderRepository.findByCommandCommandId(commandId);
            if (lines.size() < 3) throw new IllegalStateException("Option B nécessite au moins 3 articles.");
            LineOrder third = lines.stream().sorted(Comparator.comparing(LineOrder::getUnitPrice))
                    .collect(Collectors.toList()).get(2);
            double savedB = Math.round(third.getUnitPrice().doubleValue() * 0.50 * 100.0) / 100.0;
            newTotal = Math.round((total - savedB) * 100.0) / 100.0;
        } else {
            throw new IllegalArgumentException("Option invalide. Choisir 'A' ou 'B'.");
        }

        command.setOriginalTotal(total);
        command.setDiscountApplied(true);
        command.setDiscountOption(option.toUpperCase());
        command.setAmount(String.format(java.util.Locale.US, "%.2f", newTotal));
        return toDTO(commandRepository.save(command));
    }

    // ── Points relais ─────────────────────────────────────────────────────────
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

    // ── Choisir point relais ──────────────────────────────────────────────────
    @Override
    @Transactional
    public CommandDTO chooseRelayPoint(Long commandId, String name, String address) {
        Command command = commandRepository.findById(commandId)
                .orElseThrow(() -> new RuntimeException("Command not found: " + commandId));
        if (command.getDeliveryType() != DeliveryType.RELAY_POINT) {
            throw new IllegalStateException("Cette commande est en livraison à domicile.");
        }
        command.setRelayPointName(name);
        command.setRelayPointAddress(address);
        return toDTO(commandRepository.save(command));
    }

    // ── Mise à jour statut livraison ──────────────────────────────────────────
    @Override
    @Transactional
    public CommandDTO updateDeliveryStatus(Long id, String status, LocalDate estimatedDate, String notes) {
        Command command = commandRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Command not found: " + id));
        command.setDeliveryStatus(DeliveryStatus.valueOf(status));
        if (estimatedDate != null) command.setEstimatedDeliveryDate(estimatedDate);
        if (notes != null)         command.setDeliveryNotes(notes);
        return toDTO(commandRepository.save(command));
    }

    // ── Génération facture PDF ────────────────────────────────────────────────
    @Override
    public byte[] generateInvoice(Long commandId) {
        Command command = commandRepository.findById(commandId)
                .orElseThrow(() -> new RuntimeException("Command not found: " + commandId));
        List<LineOrder> lines = lineOrderRepository.findByCommandCommandId(commandId);

        // Si pas de LineOrder, créer une ligne synthétique depuis le service direct de la commande
        if (lines.isEmpty() && command.getService() != null) {
            LineOrder synthetic = new LineOrder();
            synthetic.setService(command.getService());
            synthetic.setQuantity(1);
            synthetic.setUnitPrice(command.getService().getPrice());
            synthetic.setTotalPrice(command.getService().getPrice());
            lines = java.util.List.of(synthetic);
        }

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

            // ── HEADER BAND ──────────────────────────────────────────────────
            Table header = new Table(UnitValue.createPercentArray(new float[]{60, 40}))
                    .setWidth(UnitValue.createPercentValue(100));

            Cell logoCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                    .setBackgroundColor(headerBg).setPadding(20);

            // Logo + nom sur la même ligne
            Table brandRow = new Table(UnitValue.createPercentArray(new float[]{12, 88}))
                    .setWidth(UnitValue.createPercentValue(100)).setMarginBottom(4);
            Cell imgCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                    .setVerticalAlignment(com.itextpdf.layout.properties.VerticalAlignment.MIDDLE).setPadding(0);
            try {
                java.io.InputStream logoStream = getClass().getClassLoader().getResourceAsStream("mawalni-logo.png");
                if (logoStream != null) {
                    com.itextpdf.io.image.ImageData imgData = com.itextpdf.io.image.ImageDataFactory.create(logoStream.readAllBytes());
                    com.itextpdf.layout.element.Image logoImg = new com.itextpdf.layout.element.Image(imgData)
                            .setHeight(24).setAutoScaleWidth(true);
                    imgCell.add(logoImg);
                }
            } catch (Exception ignored) {}
            brandRow.addCell(imgCell);
            Cell nameCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                    .setVerticalAlignment(com.itextpdf.layout.properties.VerticalAlignment.MIDDLE).setPadding(0).setPaddingLeft(8);
            nameCell.add(new Paragraph("MAWALNI").setFont(bold).setFontSize(26).setFontColor(white).setMargin(0));
            brandRow.addCell(nameCell);
            logoCell.add(brandRow);

            logoCell.add(new Paragraph("Marketplace Financière").setFont(regular).setFontSize(9).setFontColor(new DeviceRgb(147, 197, 253)));
            logoCell.add(new Paragraph("pour PMEs Tunisiennes").setFont(regular).setFontSize(9).setFontColor(new DeviceRgb(147, 197, 253)));
            header.addCell(logoCell);

            Cell invoiceCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                    .setBackgroundColor(primary).setPadding(20).setTextAlignment(TextAlignment.RIGHT);
            invoiceCell.add(new Paragraph("INVOICE").setFont(bold).setFontSize(20).setFontColor(white));
            invoiceCell.add(new Paragraph("No. FAC-2026-" + String.format("%04d", commandId))
                    .setFont(bold).setFontSize(11).setFontColor(white));
            invoiceCell.add(new Paragraph("Date: " + (command.getCreatedAt() != null
                    ? command.getCreatedAt().toLocalDate().toString() : "N/A"))
                    .setFont(regular).setFontSize(9).setFontColor(new DeviceRgb(191, 219, 254)));
            header.addCell(invoiceCell);
            document.add(header);

            // ── STATUT BADGE ─────────────────────────────────────────────────
            document.add(new Paragraph(" ").setMarginBottom(4));
            Table statusRow = new Table(UnitValue.createPercentArray(new float[]{70, 30}))
                    .setWidth(UnitValue.createPercentValue(100));
            Cell emptyCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER);
            statusRow.addCell(emptyCell);
            Cell statusCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                    .setBackgroundColor(new DeviceRgb(220, 252, 231)).setPadding(8).setTextAlignment(TextAlignment.CENTER);
            statusCell.add(new Paragraph("✓  PAID").setFont(bold).setFontSize(11).setFontColor(green));
            statusRow.addCell(statusCell);
            document.add(statusRow);

            document.add(new Paragraph(" ").setMarginBottom(6));

            // ── INFOS CLIENT / VENDEUR ────────────────────────────────────────
            Table infoTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                    .setWidth(UnitValue.createPercentValue(100));

            Cell fromCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                    .setBackgroundColor(lightGray).setPadding(14);
            fromCell.add(new Paragraph("FROM").setFont(bold).setFontSize(8).setFontColor(gray));
            fromCell.add(new Paragraph("Mawalni Platform").setFont(bold).setFontSize(11).setFontColor(dark));
            fromCell.add(new Paragraph("Tunis, Tunisie").setFont(regular).setFontSize(9).setFontColor(gray));
            fromCell.add(new Paragraph("contact@mawalni.tn").setFont(regular).setFontSize(9).setFontColor(gray));
            infoTable.addCell(fromCell);

            Cell toCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                    .setBackgroundColor(new DeviceRgb(239, 246, 255)).setPadding(14);
            toCell.add(new Paragraph("BILLED TO").setFont(bold).setFontSize(8).setFontColor(gray));
            if (command.getUser() != null) {
                toCell.add(new Paragraph(command.getUser().getName()).setFont(bold).setFontSize(11).setFontColor(dark));
                if (command.getUser().getEmail() != null)
                    toCell.add(new Paragraph(command.getUser().getEmail()).setFont(regular).setFontSize(9).setFontColor(gray));
            }
            infoTable.addCell(toCell);
            document.add(infoTable);

            document.add(new Paragraph(" ").setMarginBottom(8));

            // ── LIVRAISON ─────────────────────────────────────────────────────
            if (command.getDeliveryType() != null) {
                Table delivTable = new Table(new float[]{1f})
                        .setWidth(UnitValue.createPercentValue(100));
                Cell delivCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                        .setBackgroundColor(new DeviceRgb(254, 249, 195)).setPadding(10);
                String delivMode = command.getDeliveryType() == DeliveryType.HOME_DELIVERY
                        ? "Home Delivery" : "Relay Point";
                String delivDetail = command.getRelayPointName() != null
                        ? " — " + command.getRelayPointName() + " (" + command.getRelayPointAddress() + ")" : "";
                delivCell.add(new Paragraph("DELIVERY METHOD: " + delivMode + delivDetail)
                        .setFont(bold).setFontSize(9).setFontColor(new DeviceRgb(120, 53, 15)));
                if (command.getEstimatedDeliveryDate() != null)
                    delivCell.add(new Paragraph("Estimated date: " + command.getEstimatedDeliveryDate())
                            .setFont(regular).setFontSize(9).setFontColor(new DeviceRgb(120, 53, 15)));
                delivTable.addCell(delivCell);
                document.add(delivTable);
                document.add(new Paragraph(" ").setMarginBottom(6));
            }

            // ── TABLEAU ARTICLES ──────────────────────────────────────────────
            float[] colWidths = {220f, 60f, 100f, 100f};
            Table table = new Table(colWidths).setWidth(UnitValue.createPercentValue(100));

            // En-têtes
            for (String h : new String[]{"ITEM / SERVICE", "QTY", "UNIT PRICE (EXCL. TAX)", "TOTAL (EXCL. TAX)"}) {
                table.addHeaderCell(new Cell()
                        .add(new Paragraph(h).setFont(bold).setFontSize(9).setFontColor(white))
                        .setBackgroundColor(headerBg)
                        .setPadding(10)
                        .setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
            }

            // Lignes
            boolean alt = false;
            for (LineOrder line : lines) {
                DeviceRgb rowBg = alt ? lightGray : white;
                String name  = line.getService() != null ? line.getService().getNameService() : "Service";
                int    qty   = line.getQuantity() != null ? line.getQuantity() : 0;
                double price = line.getUnitPrice() != null ? line.getUnitPrice().doubleValue() : 0;
                double total = qty * price;

                table.addCell(new Cell().add(new Paragraph(name).setFont(regular).setFontSize(10).setFontColor(dark))
                        .setBackgroundColor(rowBg).setPadding(9).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
                table.addCell(new Cell().add(new Paragraph(String.valueOf(qty)).setFont(regular).setFontSize(10).setFontColor(dark).setTextAlignment(TextAlignment.CENTER))
                        .setBackgroundColor(rowBg).setPadding(9).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
                table.addCell(new Cell().add(new Paragraph(String.format("%.2f TND", price)).setFont(regular).setFontSize(10).setFontColor(dark).setTextAlignment(TextAlignment.RIGHT))
                        .setBackgroundColor(rowBg).setPadding(9).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
                table.addCell(new Cell().add(new Paragraph(String.format("%.2f TND", total)).setFont(bold).setFontSize(10).setFontColor(dark).setTextAlignment(TextAlignment.RIGHT))
                        .setBackgroundColor(rowBg).setPadding(9).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
                alt = !alt;
            }
            document.add(table);

            // ── TOTAUX ────────────────────────────────────────────────────────
            double amountHT = parseOrZero(command.getAmount());
            double tax      = Math.round(amountHT * 0.07 * 100) / 100.0;
            double ttc      = Math.round(amountHT * 1.07 * 100) / 100.0;

            Table totals = new Table(UnitValue.createPercentArray(new float[]{60, 40}))
                    .setWidth(UnitValue.createPercentValue(100));
            totals.addCell(new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));

            Table totalsRight = new Table(UnitValue.createPercentArray(new float[]{60, 40}))
                    .setWidth(UnitValue.createPercentValue(100));

            if (command.isDiscountApplied()) {
                addTotalRow(totalsRight, "Discount Option " + command.getDiscountOption(),
                        "- " + String.format("%.2f TND", command.getOriginalTotal() - amountHT),
                        regular, green, new DeviceRgb(240, 253, 244));
            }
            addTotalRow(totalsRight, "Subtotal (excl. tax)", String.format("%.2f TND", amountHT), regular, dark, white);
            addTotalRow(totalsRight, "VAT (7%)", String.format("%.2f TND", tax), regular, gray, lightGray);

            // Ligne TTC en surbrillance
            Cell ttcLabel = new Cell().add(new Paragraph("TOTAL INCL. TAX").setFont(bold).setFontSize(12).setFontColor(white))
                    .setBackgroundColor(primary).setPadding(12).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER);
            Cell ttcValue = new Cell().add(new Paragraph(String.format("%.2f TND", ttc)).setFont(bold).setFontSize(12).setFontColor(white).setTextAlignment(TextAlignment.RIGHT))
                    .setBackgroundColor(primary).setPadding(12).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER);
            totalsRight.addCell(ttcLabel);
            totalsRight.addCell(ttcValue);

            totals.addCell(new Cell().add(totalsRight).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
            document.add(totals);

            // ── PIED DE PAGE ──────────────────────────────────────────────────
            document.add(new Paragraph(" ").setMarginTop(20));
            Table footer = new Table(new float[]{1f}).setWidth(UnitValue.createPercentValue(100));
            Cell footerCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                    .setBackgroundColor(headerBg).setPadding(14).setTextAlignment(TextAlignment.CENTER);
            footerCell.add(new Paragraph("Thank you for your trust — Mawalni © 2026")
                    .setFont(bold).setFontSize(10).setFontColor(white));
            footerCell.add(new Paragraph("This invoice is automatically generated and is legally binding.")
                    .setFont(italic).setFontSize(8).setFontColor(new DeviceRgb(147, 197, 253)));
            footer.addCell(footerCell);
            document.add(footer);

            document.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Invoice generation error: " + e.getMessage(), e);
        }
    }

    private void addTotalRow(Table table, String label, String value, PdfFont font, DeviceRgb color, DeviceRgb bg) {
        table.addCell(new Cell().add(new Paragraph(label).setFont(font).setFontSize(10).setFontColor(color))
                .setBackgroundColor(bg).setPadding(8).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
        table.addCell(new Cell().add(new Paragraph(value).setFont(font).setFontSize(10).setFontColor(color).setTextAlignment(TextAlignment.RIGHT))
                .setBackgroundColor(bg).setPadding(8).setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
    }

    private double parseOrZero(String val) {
        if (val == null || val.isBlank()) return 0.0;
        try { return Double.parseDouble(val); }
        catch (NumberFormatException e) { return 0.0; }
    }
}
