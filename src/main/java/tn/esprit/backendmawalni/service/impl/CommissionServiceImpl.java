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
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.CommissionReportDTO;
import tn.esprit.backendmawalni.entities.PartnerEntreprise;
import tn.esprit.backendmawalni.entities.Payment;
import tn.esprit.backendmawalni.repository.PartnerEntrepriseRepository;
import tn.esprit.backendmawalni.repository.PaymentRepository;
import tn.esprit.backendmawalni.service.ICommissionService;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommissionServiceImpl implements ICommissionService {

    private static final double COMMISSION_RATE = 0.02;

    private final PaymentRepository paymentRepository;
    private final PartnerEntrepriseRepository partnerEntrepriseRepository;

    @Override
    public CommissionReportDTO getCommissionByPartner(Long partnerEntrepriseId) {
        PartnerEntreprise partner = partnerEntrepriseRepository.findById(partnerEntrepriseId)
                .orElseThrow(() -> new RuntimeException("Partner not found: " + partnerEntrepriseId));

        List<Payment> payments = paymentRepository.findByPartnerEntrepriseId(partnerEntrepriseId);

        // Fenêtre glissante de 30 jours — rapport clôturé tous les 30 jours
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start30 = now.minusDays(30).withHour(0).withMinute(0).withSecond(0).withNano(0);
        List<Payment> recent = payments.stream()
                .filter(p -> p.getCreatedAt() != null && !p.getCreatedAt().isBefore(start30))
                .collect(Collectors.toList());

        // Si aucun paiement dans les 30 derniers jours, afficher tous les paiements disponibles
        if (recent.isEmpty()) {
            recent = payments;
        }

        double totalSales = recent.stream()
                .mapToDouble(p -> parseOrZero(p.getAmount()))
                .sum();
        double commissionAmount = Math.round(totalSales * COMMISSION_RATE * 100) / 100.0;
        double netAmount = Math.round((totalSales - commissionAmount) * 100) / 100.0;

        List<CommissionReportDTO.PaymentDetailDTO> details = recent.stream().map(p -> {
            String serviceName = (p.getCommand() != null && p.getCommand().getService() != null)
                    ? p.getCommand().getService().getNameService() : "N/A";
            String clientName = (p.getCommand() != null && p.getCommand().getUser() != null)
                    ? p.getCommand().getUser().getName() : "N/A";
            return CommissionReportDTO.PaymentDetailDTO.builder()
                    .paymentId(p.getPaymentId())
                    .transactionId(p.getTransactionId())
                    .amount(p.getAmount())
                    .currency(p.getCurrency() != null ? p.getCurrency() : "TND")
                    .status(p.getStatus() != null ? p.getStatus().name() : "N/A")
                    .createdAt(p.getCreatedAt() != null ? p.getCreatedAt().toString() : "N/A")
                    .serviceName(serviceName)
                    .clientName(clientName)
                    .build();
        }).collect(Collectors.toList());

        String displayName = (partner.getCompanyName() != null && !partner.getCompanyName().isBlank())
                ? partner.getCompanyName() : partner.getIdentification();
        String partnerUserName = (partner.getUser() != null) ? partner.getUser().getName() : "N/A";

        return CommissionReportDTO.builder()
                .partnerEntrepriseId(partnerEntrepriseId)
                .partnerName(partnerUserName)
                .companyName(displayName)
                .period(currentSemesterLabel())
                .totalSales(totalSales)
                .commissionRate(COMMISSION_RATE)
                .commissionAmount(commissionAmount)
                .netAmount(netAmount)
                .payments(details)
                .build();
    }

    @Override
    public List<CommissionReportDTO> getAllCommissions() {
        List<PartnerEntreprise> partners = partnerEntrepriseRepository.findAll();
        List<CommissionReportDTO> result = new ArrayList<>();
        for (PartnerEntreprise p : partners) {
            try {
                result.add(getCommissionByPartner(p.getPartnerEntrepriseId()));
            } catch (Exception ignored) {}
        }
        return result;
    }

    @Override
    public byte[] generateCommissionPdf(Long partnerEntrepriseId) {
        CommissionReportDTO report = getCommissionByPartner(partnerEntrepriseId);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);
            document.setMargins(40, 50, 40, 50);

            PdfFont bold    = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);
            PdfFont italic  = PdfFontFactory.createFont(StandardFonts.HELVETICA_OBLIQUE);

            DeviceRgb primary   = new DeviceRgb(37, 99, 235);
            DeviceRgb dark      = new DeviceRgb(15, 23, 42);
            DeviceRgb gray      = new DeviceRgb(107, 114, 128);
            DeviceRgb lightGray = new DeviceRgb(243, 244, 246);
            DeviceRgb white     = new DeviceRgb(255, 255, 255);
            DeviceRgb headerBg  = new DeviceRgb(30, 58, 138);
            DeviceRgb orange    = new DeviceRgb(234, 88, 12);

            // ── HEADER ──────────────────────────────────────────────────────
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

            logoCell.add(new Paragraph("Rapport de Commission Mensuel").setFont(regular).setFontSize(9)
                    .setFontColor(new DeviceRgb(147, 197, 253)));
            header.addCell(logoCell);

            Cell titleCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                    .setBackgroundColor(primary).setPadding(20).setTextAlignment(TextAlignment.RIGHT);
            titleCell.add(new Paragraph("COMMISSION").setFont(bold).setFontSize(20).setFontColor(white));
            titleCell.add(new Paragraph("Période : " + report.getPeriod())
                    .setFont(bold).setFontSize(11).setFontColor(white));
            titleCell.add(new Paragraph("Taux : " + (int)(report.getCommissionRate() * 100) + "%")
                    .setFont(regular).setFontSize(9).setFontColor(new DeviceRgb(191, 219, 254)));
            header.addCell(titleCell);
            document.add(header);

            document.add(new Paragraph(" ").setMarginBottom(10));

            // ── PARTNER INFO ─────────────────────────────────────────────────
            Table infoTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}))
                    .setWidth(UnitValue.createPercentValue(100));

            Cell partnerCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                    .setBackgroundColor(lightGray).setPadding(14);
            partnerCell.add(new Paragraph("PARTENAIRE").setFont(bold).setFontSize(8).setFontColor(gray));
            partnerCell.add(new Paragraph(report.getCompanyName()).setFont(bold).setFontSize(13).setFontColor(dark));
            partnerCell.add(new Paragraph("Responsable : " + report.getPartnerName())
                    .setFont(regular).setFontSize(9).setFontColor(gray));
            infoTable.addCell(partnerCell);

            Cell summaryCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                    .setBackgroundColor(new DeviceRgb(255, 237, 213)).setPadding(14);
            summaryCell.add(new Paragraph("RÉSUMÉ").setFont(bold).setFontSize(8).setFontColor(gray));
            summaryCell.add(new Paragraph("Ventes totales : " + String.format("%.2f TND", report.getTotalSales()))
                    .setFont(bold).setFontSize(11).setFontColor(dark));
            summaryCell.add(new Paragraph("Commission (2%) : " + String.format("%.2f TND", report.getCommissionAmount()))
                    .setFont(bold).setFontSize(11).setFontColor(orange));
            summaryCell.add(new Paragraph("Net partenaire : " + String.format("%.2f TND", report.getNetAmount()))
                    .setFont(bold).setFontSize(11).setFontColor(new DeviceRgb(22, 163, 74)));
            infoTable.addCell(summaryCell);
            document.add(infoTable);

            document.add(new Paragraph(" ").setMarginBottom(10));

            // ── PAYMENTS TABLE ───────────────────────────────────────────────
            document.add(new Paragraph("Détail des paiements").setFont(bold).setFontSize(12).setFontColor(dark)
                    .setMarginBottom(6));

            Table table = new Table(UnitValue.createPercentArray(new float[]{15, 25, 20, 15, 25}))
                    .setWidth(UnitValue.createPercentValue(100));

            for (String h : new String[]{"ID", "Service", "Client", "Montant", "Date"}) {
                table.addHeaderCell(new Cell()
                        .add(new Paragraph(h).setFont(bold).setFontSize(9).setFontColor(white))
                        .setBackgroundColor(headerBg).setPadding(8)
                        .setBorder(com.itextpdf.layout.borders.Border.NO_BORDER));
            }

            boolean alt = false;
            for (CommissionReportDTO.PaymentDetailDTO p : report.getPayments()) {
                DeviceRgb rowBg = alt ? lightGray : white;
                String dateStr = p.getCreatedAt() != null && p.getCreatedAt().length() > 10
                        ? p.getCreatedAt().substring(0, 10) : p.getCreatedAt();
                table.addCell(rowCell(String.valueOf(p.getPaymentId()), regular, dark, rowBg));
                table.addCell(rowCell(p.getServiceName(), regular, dark, rowBg));
                table.addCell(rowCell(p.getClientName(), regular, dark, rowBg));
                table.addCell(rowCell(p.getAmount() + " " + p.getCurrency(), bold, dark, rowBg));
                table.addCell(rowCell(dateStr, regular, gray, rowBg));
                alt = !alt;
            }

            if (report.getPayments().isEmpty()) {
                Cell emptyCell = new Cell(1, 5)
                        .add(new Paragraph("Aucun paiement sur cette période").setFont(italic)
                                .setFontSize(10).setFontColor(gray).setTextAlignment(TextAlignment.CENTER))
                        .setBorder(com.itextpdf.layout.borders.Border.NO_BORDER).setPadding(14);
                table.addCell(emptyCell);
            }
            document.add(table);

            // ── FOOTER ───────────────────────────────────────────────────────
            document.add(new Paragraph(" ").setMarginTop(20));
            Table footer = new Table(new float[]{1f}).setWidth(UnitValue.createPercentValue(100));
            Cell footerCell = new Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                    .setBackgroundColor(headerBg).setPadding(14).setTextAlignment(TextAlignment.CENTER);
            footerCell.add(new Paragraph("Mawalni © 2026 — Rapport généré automatiquement")
                    .setFont(bold).setFontSize(10).setFontColor(white));
            footerCell.add(new Paragraph("Ce document est confidentiel et destiné uniquement au partenaire concerné.")
                    .setFont(italic).setFontSize(8).setFontColor(new DeviceRgb(147, 197, 253)));
            footer.addCell(footerCell);
            document.add(footer);

            document.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Erreur génération PDF commission : " + e.getMessage(), e);
        }
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private Cell rowCell(String text, PdfFont font, DeviceRgb color, DeviceRgb bg) {
        return new Cell()
                .add(new Paragraph(text != null ? text : "").setFont(font).setFontSize(9).setFontColor(color))
                .setBackgroundColor(bg).setPadding(8)
                .setBorder(com.itextpdf.layout.borders.Border.NO_BORDER);
    }

    private double parseOrZero(String val) {
        if (val == null || val.isBlank()) return 0.0;
        try { return Double.parseDouble(val); } catch (NumberFormatException e) { return 0.0; }
    }

    private String currentSemesterLabel() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = now.minusDays(30);
        // Format : "03 Mai 2026 → 02 Juin 2026"
        String[] months = {"Jan","Fév","Mar","Avr","Mai","Juin",
                           "Juil","Août","Sep","Oct","Nov","Déc"};
        String from = String.format("%02d %s %d",
                start.getDayOfMonth(), months[start.getMonthValue()-1], start.getYear());
        String to   = String.format("%02d %s %d",
                now.getDayOfMonth(), months[now.getMonthValue()-1], now.getYear());
        return from + " → " + to;
    }
}
