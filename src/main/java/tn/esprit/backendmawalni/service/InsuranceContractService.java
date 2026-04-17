package tn.esprit.backendmawalni.service;

import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.canvas.draw.SolidLine;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.Insurance;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.Role;
import tn.esprit.backendmawalni.repository.InsuranceRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.io.ByteArrayOutputStream;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class InsuranceContractService {

    private final InsuranceRepository    insuranceRepository;
    private final UserRepository         userRepository;
    private final InsurancePricingService pricingService;

    private static final DeviceRgb PRIMARY  = new DeviceRgb(29,  106, 229);
    private static final DeviceRgb DARK     = new DeviceRgb(15,  23,  42);
    private static final DeviceRgb MUTED    = new DeviceRgb(91,  106, 132);
    private static final DeviceRgb GREEN    = new DeviceRgb(22,  163, 74);
    private static final DeviceRgb BORDER   = new DeviceRgb(226, 232, 240);
    private static final DeviceRgb PURPLE   = new DeviceRgb(124, 58,  237);

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.ENGLISH);

    // ── Public entry point ────────────────────────────────────────────────────
    public byte[] generateContract(Long insuranceId) throws Exception {
        Insurance ins = insuranceRepository.findById(insuranceId)
                .orElseThrow(() -> new RuntimeException("Insurance not found: " + insuranceId));

        User admin = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.Admin && u.getSignatureUrl() != null)
                .findFirst().orElse(null);

        // ── Compute personalised pricing via DSO4 model ───────────────────────
        InsurancePricingService.PricingResult pricing = computePricing(ins);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PdfDocument pdfDoc = new PdfDocument(new PdfWriter(baos));
        Document    doc    = new Document(pdfDoc, PageSize.A4);
        doc.setMargins(40, 50, 40, 50);

        PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);
        PdfFont bold    = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
        PdfFont italic  = PdfFontFactory.createFont(StandardFonts.HELVETICA_OBLIQUE);

        addHeader(doc, bold, regular, ins);
        addDivider(doc);
        addPartiesSection(doc, bold, regular, italic, ins);
        addDivider(doc);
        addPolicyTermsSection(doc, bold, regular, ins);
        addDivider(doc);
        addRiskProfileSection(doc, bold, regular, italic, ins, pricing);
        addDivider(doc);
        addConditionsSection(doc, bold, regular, italic);
        addDivider(doc);
        addSignatureSection(doc, bold, regular, ins, admin);
        addFooter(doc, italic, ins);

        doc.close();
        return baos.toByteArray();
    }

    // ── Compute personalised pricing ──────────────────────────────────────────
    private InsurancePricingService.PricingResult computePricing(Insurance ins) {
        InsurancePricingService.InsuranceProfile profile = new InsurancePricingService.InsuranceProfile();
        User u = ins.getUser();
        profile.loanAmount     = ins.getCoverageAmount();
        profile.durationMonths = 12; // default; override from linked loan if available
        profile.interestRate   = 10.0;
        if (ins.getMicroloan() != null) {
            if (ins.getMicroloan().getDurationMonths() != null)
                profile.durationMonths = ins.getMicroloan().getDurationMonths();
            if (ins.getMicroloan().getInterestRate() != null)
                profile.interestRate = ins.getMicroloan().getInterestRate();
        }
        if (u != null) {
            profile.salary           = u.getSalary() != null ? u.getSalary() : 0;
            profile.isMarried        = u.getMaritalStatus() != null
                    && u.getMaritalStatus().name().equals("MARRIED");
            profile.numberOfChildren = u.getNumberOfChildren() != null ? u.getNumberOfChildren() : 0;
            profile.isOwner          = u.getHousingStatus() != null
                    && u.getHousingStatus().name().equals("OWNER");
        }
        profile.age          = 35; // default
        profile.avgDebtRatio = profile.salary > 0
                ? (profile.loanAmount / profile.durationMonths) / profile.salary : 0.35;
        return pricingService.price(profile);
    }

    // ── Header ────────────────────────────────────────────────────────────────
    private void addHeader(Document doc, PdfFont bold, PdfFont regular, Insurance ins) throws Exception {
        Table topBar = new Table(UnitValue.createPercentArray(new float[]{1}))
                .setWidth(UnitValue.createPercentValue(100))
                .setBackgroundColor(PURPLE).setBorder(Border.NO_BORDER);
        Cell hCell = new Cell().setBorder(Border.NO_BORDER).setPadding(20);
        hCell.add(new Paragraph("MAWALNI MICROFINANCE")
                .setFont(bold).setFontSize(20).setFontColor(new DeviceRgb(255, 255, 255))
                .setTextAlignment(TextAlignment.CENTER));
        hCell.add(new Paragraph("INSURANCE POLICY CONTRACT")
                .setFont(bold).setFontSize(14).setFontColor(new DeviceRgb(221, 214, 254))
                .setTextAlignment(TextAlignment.CENTER).setMarginTop(4));
        topBar.addCell(hCell);
        doc.add(topBar);
        doc.add(new Paragraph(" ").setFontSize(6));

        Table refRow = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
                .setWidth(UnitValue.createPercentValue(100)).setBorder(Border.NO_BORDER);
        Cell left = new Cell().setBorder(Border.NO_BORDER);
        left.add(new Paragraph("Policy No.").setFont(bold).setFontSize(8).setFontColor(MUTED));
        left.add(new Paragraph("INS-" + String.format("%06d", ins.getInsuranceId()))
                .setFont(bold).setFontSize(13).setFontColor(PURPLE));
        Cell right = new Cell().setBorder(Border.NO_BORDER).setTextAlignment(TextAlignment.RIGHT);
        right.add(new Paragraph("Date of Issue").setFont(bold).setFontSize(8).setFontColor(MUTED)
                .setTextAlignment(TextAlignment.RIGHT));
        right.add(new Paragraph(LocalDate.now().format(DATE_FMT))
                .setFont(regular).setFontSize(10).setFontColor(DARK)
                .setTextAlignment(TextAlignment.RIGHT));
        refRow.addCell(left); refRow.addCell(right);
        doc.add(refRow);
    }

    // ── Parties ───────────────────────────────────────────────────────────────
    private void addPartiesSection(Document doc, PdfFont bold, PdfFont regular,
                                   PdfFont italic, Insurance ins) throws Exception {
        doc.add(sectionTitle("1. PARTIES TO THE AGREEMENT", bold));
        Table t = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
                .setWidth(UnitValue.createPercentValue(100)).setBorder(Border.NO_BORDER).setMarginTop(6);

        Cell insurer = infoCard(bold, regular);
        insurer.add(new Paragraph("THE INSURER").setFont(bold).setFontSize(8).setFontColor(PURPLE).setMarginBottom(4));
        insurer.add(lv("Name:",    "Mawalni Microfinance S.A.", bold, regular));
        insurer.add(lv("Address:", "Avenue Habib Bourguiba, Tunis", bold, regular));
        insurer.add(lv("Phone:",   "+216 71 000 000", bold, regular));
        insurer.add(lv("Email:",   "contact@mawalni.tn", bold, regular));
        t.addCell(insurer);

        Cell insured = infoCard(bold, regular);
        insured.add(new Paragraph("THE INSURED").setFont(bold).setFontSize(8).setFontColor(GREEN).setMarginBottom(4));
        User u = ins.getUser();
        insured.add(lv("Name:",      u != null ? u.getName()  : "—", bold, regular));
        insured.add(lv("Email:",     u != null ? u.getEmail() : "—", bold, regular));
        insured.add(lv("Client ID:", u != null ? "USR-" + u.getUserId() : "—", bold, regular));
        if (ins.getMicroloan() != null)
            insured.add(lv("Linked Loan:", "MWL-" + String.format("%06d", ins.getMicroloan().getLoanId()), bold, regular));
        t.addCell(insured);
        doc.add(t);

        doc.add(new Paragraph(
                "This Insurance Policy Contract (the \"Policy\") is entered into as of " +
                LocalDate.now().format(DATE_FMT) +
                ", between the Insurer and the Insured identified above.")
                .setFont(italic).setFontSize(9).setFontColor(MUTED).setMarginTop(8));
    }

    // ── Policy terms ──────────────────────────────────────────────────────────
    private void addPolicyTermsSection(Document doc, PdfFont bold, PdfFont regular,
                                       Insurance ins) throws Exception {
        doc.add(sectionTitle("2. POLICY TERMS", bold));

        Table grid = new Table(UnitValue.createPercentArray(new float[]{1, 1, 1, 1}))
                .setWidth(UnitValue.createPercentValue(100)).setBorder(Border.NO_BORDER).setMarginTop(6);
        grid.addCell(metricCard("Policy Type",    ins.getType(), "Insurance category", bold, regular, PURPLE));
        grid.addCell(metricCard("Coverage Amount",
                String.format("%.2f TND", ins.getCoverageAmount()), "Maximum payout", bold, regular, PRIMARY));
        grid.addCell(metricCard("Monthly Premium",
                String.format("%.2f TND", ins.getPremium()), "Per month", bold, regular, GREEN));
        grid.addCell(metricCard("Status", ins.getStatus().name(), "Current status", bold, regular,
                "ACTIVE".equals(ins.getStatus().name()) ? GREEN : MUTED));
        doc.add(grid);

        doc.add(new Paragraph(" ").setFontSize(4));

        Table dates = new Table(UnitValue.createPercentArray(new float[]{1, 1, 1}))
                .setWidth(UnitValue.createPercentValue(100)).setBorder(Border.NO_BORDER).setMarginTop(4);
        dates.addCell(dateCard("Issue Date",  LocalDate.now().format(DATE_FMT), bold, regular));
        dates.addCell(dateCard("Start Date",  ins.getStartDate() != null ? ins.getStartDate().format(DATE_FMT) : "—", bold, regular));
        dates.addCell(dateCard("End Date",    ins.getEndDate()   != null ? ins.getEndDate().format(DATE_FMT)   : "—", bold, regular));
        doc.add(dates);
    }

    // ── Risk Profile (personalised) ───────────────────────────────────────────
    private void addRiskProfileSection(Document doc, PdfFont bold, PdfFont regular,
                                       PdfFont italic, Insurance ins,
                                       InsurancePricingService.PricingResult pricing) throws Exception {
        doc.add(sectionTitle("3. PERSONALISED RISK PROFILE & PREMIUM CALCULATION", bold));

        doc.add(new Paragraph(
                "The premium rate for this policy has been individually calculated using the DSO4 AI pricing model, " +
                "based on the insured's financial and personal profile at the time of subscription.")
                .setFont(italic).setFontSize(9).setFontColor(MUTED).setMarginTop(4).setFixedLeading(13));

        doc.add(new Paragraph(" ").setFontSize(4));

        // Risk level banner
        DeviceRgb riskColor = "LOW".equals(pricing.riskLevel) ? GREEN
                : "MEDIUM".equals(pricing.riskLevel) ? new DeviceRgb(217, 119, 6)
                : new DeviceRgb(220, 38, 38);

        Table riskBanner = new Table(UnitValue.createPercentArray(new float[]{1}))
                .setWidth(UnitValue.createPercentValue(100)).setBorder(Border.NO_BORDER);
        Cell riskCell = new Cell().setBorder(Border.NO_BORDER)
                .setBackgroundColor(riskColor).setPadding(12);
        riskCell.add(new Paragraph("RISK LEVEL: " + pricing.riskLevel)
                .setFont(bold).setFontSize(13).setFontColor(new DeviceRgb(255, 255, 255))
                .setTextAlignment(TextAlignment.CENTER));
        riskCell.add(new Paragraph(pricing.riskExplanation)
                .setFont(regular).setFontSize(9).setFontColor(new DeviceRgb(255, 255, 255))
                .setTextAlignment(TextAlignment.CENTER).setMarginTop(2));
        riskBanner.addCell(riskCell);
        doc.add(riskBanner);

        doc.add(new Paragraph(" ").setFontSize(6));

        // Premium metrics grid
        Table metrics = new Table(UnitValue.createPercentArray(new float[]{1, 1, 1}))
                .setWidth(UnitValue.createPercentValue(100)).setBorder(Border.NO_BORDER).setMarginTop(4);
        metrics.addCell(metricCard("Premium Rate",
                String.format("%.2f%%", pricing.premiumRate), "% of loan / month", bold, regular, PURPLE));
        metrics.addCell(metricCard("Monthly Premium",
                String.format("%.2f TND", pricing.monthlyPremium), "Charged each instalment", bold, regular, PRIMARY));
        metrics.addCell(metricCard("Annual Premium",
                String.format("%.2f TND", pricing.annualPremium), "Total per year", bold, regular, GREEN));
        doc.add(metrics);

        doc.add(new Paragraph(" ").setFontSize(6));

        // Profile factors table
        doc.add(new Paragraph("Profile factors used in pricing:")
                .setFont(bold).setFontSize(9).setFontColor(DARK).setMarginTop(6).setMarginBottom(4));

        User u = ins.getUser();
        Table factors = new Table(UnitValue.createPercentArray(new float[]{2, 3}))
                .setWidth(UnitValue.createPercentValue(80)).setBorder(Border.NO_BORDER);

        String[][] rows = {
            { "Coverage Amount",   String.format("%.2f TND", ins.getCoverageAmount()) },
            { "Monthly Salary",    u != null && u.getSalary() != null ? String.format("%.2f TND", u.getSalary()) : "Not provided" },
            { "Marital Status",    u != null && u.getMaritalStatus() != null ? u.getMaritalStatus().name() : "—" },
            { "Number of Children", u != null && u.getNumberOfChildren() != null ? String.valueOf(u.getNumberOfChildren()) : "0" },
            { "Housing Status",    u != null && u.getHousingStatus() != null ? u.getHousingStatus().name() : "—" },
            { "Loan Duration",     ins.getMicroloan() != null && ins.getMicroloan().getDurationMonths() != null
                                   ? ins.getMicroloan().getDurationMonths() + " months" : "12 months" },
            { "Interest Rate",     ins.getMicroloan() != null && ins.getMicroloan().getInterestRate() != null
                                   ? String.format("%.2f%%", ins.getMicroloan().getInterestRate()) : "—" },
            { "Pricing Model",     "DSO4 Gradient Boosting (" + pricing.source + ")" }
        };

        for (int idx = 0; idx < rows.length; idx++) {
            DeviceRgb bg = idx % 2 == 0 ? new DeviceRgb(248, 250, 252) : new DeviceRgb(255, 255, 255);
            Cell kCell = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(bg).setPadding(5);
            kCell.add(new Paragraph(rows[idx][0]).setFont(bold).setFontSize(8).setFontColor(MUTED));
            Cell vCell = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(bg).setPadding(5);
            vCell.add(new Paragraph(rows[idx][1]).setFont(regular).setFontSize(9).setFontColor(DARK));
            factors.addCell(kCell);
            factors.addCell(vCell);
        }
        doc.add(factors);

        doc.add(new Paragraph(
                "Note: The premium rate is fixed at subscription and will not change during the policy period, " +
                "regardless of subsequent changes to the insured's profile.")
                .setFont(italic).setFontSize(8).setFontColor(MUTED).setMarginTop(8).setFixedLeading(12));
    }

    // ── Conditions ────────────────────────────────────────────────────────────
    private void addConditionsSection(Document doc, PdfFont bold, PdfFont regular, PdfFont italic) throws Exception {
        doc.add(sectionTitle("4. GENERAL CONDITIONS", bold));
        String[] clauses = {
            "The Insurer agrees to provide coverage as specified in Section 2 for the duration of this Policy.",
            "The Insured agrees to pay the monthly premium on time. Failure to pay may result in policy suspension.",
            "Claims must be submitted within 30 days of the insured event with supporting documentation.",
            "This Policy is automatically linked to the associated microloan and terminates upon full loan repayment.",
            "In the event of death or total disability, the outstanding loan balance will be covered up to the coverage amount.",
            "This Policy is governed by Tunisian insurance law and regulations."
        };
        for (int i = 0; i < clauses.length; i++) {
            doc.add(new Paragraph((i + 1) + ".  " + clauses[i])
                    .setFont(regular).setFontSize(9).setFontColor(DARK)
                    .setMarginTop(4).setFixedLeading(13));
        }
    }

    // ── Signatures ────────────────────────────────────────────────────────────
    private void addSignatureSection(Document doc, PdfFont bold, PdfFont regular,
                                     Insurance ins, User admin) throws Exception {
        doc.add(sectionTitle("5. SIGNATURES", bold));
        doc.add(new Paragraph(
                "By signing below, both parties confirm they have read, understood and agreed to all terms of this Policy.")
                .setFont(regular).setFontSize(9).setFontColor(MUTED).setMarginTop(6).setFixedLeading(13));
        doc.add(new Paragraph(" ").setFontSize(10));

        Table sig = new Table(UnitValue.createPercentArray(new float[]{1, 0.2f, 1}))
                .setWidth(UnitValue.createPercentValue(100)).setBorder(Border.NO_BORDER).setMarginTop(6);

        // Insurer
        Cell insurerSig = new Cell().setBorder(Border.NO_BORDER);
        insurerSig.add(new Paragraph("FOR THE INSURER").setFont(bold).setFontSize(8).setFontColor(PURPLE).setMarginBottom(2));
        insurerSig.add(new Paragraph("Mawalni Microfinance S.A.").setFont(bold).setFontSize(9).setFontColor(DARK));
        if (admin != null && admin.getSignatureUrl() != null) {
            try {
                byte[] imgBytes = loadSignatureBytes(admin.getSignatureUrl());
                Image sigImg = new Image(ImageDataFactory.create(imgBytes))
                        .setMaxWidth(140).setMaxHeight(60).setMarginTop(4).setMarginBottom(4);
                insurerSig.add(sigImg);
            } catch (Exception e) { insurerSig.add(new Paragraph(" ").setFontSize(20)); }
        } else { insurerSig.add(new Paragraph(" ").setFontSize(20)); }
        insurerSig.add(new Paragraph("_________________________________").setFont(regular).setFontSize(9).setFontColor(MUTED));
        insurerSig.add(new Paragraph(admin != null && admin.getName() != null ? admin.getName() : "Authorised Representative")
                .setFont(regular).setFontSize(8).setFontColor(MUTED));
        insurerSig.add(new Paragraph("Date: " + LocalDate.now().format(DATE_FMT))
                .setFont(regular).setFontSize(8).setFontColor(MUTED).setMarginTop(4));

        // Insured
        Cell insuredSig = new Cell().setBorder(Border.NO_BORDER);
        insuredSig.add(new Paragraph("FOR THE INSURED").setFont(bold).setFontSize(8).setFontColor(GREEN).setMarginBottom(2));
        User client = ins.getUser();
        insuredSig.add(new Paragraph(client != null ? client.getName() : "—").setFont(bold).setFontSize(9).setFontColor(DARK));
        if (client != null && client.getSignatureUrl() != null) {
            try {
                byte[] imgBytes = loadSignatureBytes(client.getSignatureUrl());
                Image sigImg = new Image(ImageDataFactory.create(imgBytes))
                        .setMaxWidth(140).setMaxHeight(60).setMarginTop(4).setMarginBottom(4);
                insuredSig.add(sigImg);
            } catch (Exception e) { insuredSig.add(new Paragraph(" ").setFontSize(20)); }
        } else { insuredSig.add(new Paragraph(" ").setFontSize(20)); }
        insuredSig.add(new Paragraph("_________________________________").setFont(regular).setFontSize(9).setFontColor(MUTED));
        insuredSig.add(new Paragraph("Insured Signature").setFont(regular).setFontSize(8).setFontColor(MUTED));
        insuredSig.add(new Paragraph("Date: " + LocalDate.now().format(DATE_FMT))
                .setFont(regular).setFontSize(8).setFontColor(MUTED).setMarginTop(4));

        sig.addCell(insurerSig);
        sig.addCell(new Cell().setBorder(Border.NO_BORDER));
        sig.addCell(insuredSig);
        doc.add(sig);
    }

    // ── Footer ────────────────────────────────────────────────────────────────
    private void addFooter(Document doc, PdfFont italic, Insurance ins) throws Exception {
        doc.add(new Paragraph(" ").setFontSize(8));
        doc.add(new Paragraph(
                "Policy INS-" + String.format("%06d", ins.getInsuranceId()) +
                " | Generated on " + LocalDate.now().format(DATE_FMT) +
                " | Mawalni Microfinance S.A. — contact@mawalni.tn")
                .setFont(italic).setFontSize(7).setFontColor(MUTED)
                .setTextAlignment(TextAlignment.CENTER));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private void addDivider(Document doc) {
        LineSeparator ls = new LineSeparator(new SolidLine(0.5f));
        ls.setStrokeColor(BORDER); ls.setMarginTop(10).setMarginBottom(10);
        doc.add(ls);
    }

    private Paragraph sectionTitle(String text, PdfFont bold) throws Exception {
        return new Paragraph(text).setFont(bold).setFontSize(10).setFontColor(DARK)
                .setMarginTop(4).setMarginBottom(2);
    }

    private Cell infoCard(PdfFont bold, PdfFont regular) {
        return new Cell().setBorder(Border.NO_BORDER)
                .setBackgroundColor(new DeviceRgb(248, 249, 252))
                .setBorderRadius(new com.itextpdf.layout.properties.BorderRadius(6))
                .setPadding(12).setMargin(4);
    }

    private Paragraph lv(String label, String value, PdfFont bold, PdfFont regular) throws Exception {
        return new Paragraph().add(new com.itextpdf.layout.element.Text(label + " ").setFont(bold).setFontSize(8).setFontColor(MUTED))
                .add(new com.itextpdf.layout.element.Text(value).setFont(regular).setFontSize(9).setFontColor(DARK))
                .setMarginBottom(3);
    }

    private Cell metricCard(String title, String value, String sub,
                             PdfFont bold, PdfFont regular, DeviceRgb color) throws Exception {
        Cell c = new Cell().setBorder(Border.NO_BORDER)
                .setBackgroundColor(new DeviceRgb(248, 249, 252))
                .setBorderRadius(new com.itextpdf.layout.properties.BorderRadius(6))
                .setPadding(10).setMargin(3);
        c.add(new Paragraph(title).setFont(bold).setFontSize(7).setFontColor(MUTED).setMarginBottom(2));
        c.add(new Paragraph(value).setFont(bold).setFontSize(11).setFontColor(color).setMarginBottom(2));
        c.add(new Paragraph(sub).setFont(regular).setFontSize(7).setFontColor(MUTED));
        return c;
    }

    private Cell dateCard(String label, String value, PdfFont bold, PdfFont regular) throws Exception {
        Cell c = new Cell().setBorder(Border.NO_BORDER)
                .setBackgroundColor(new DeviceRgb(248, 249, 252))
                .setBorderRadius(new com.itextpdf.layout.properties.BorderRadius(6))
                .setPadding(10).setMargin(3);
        c.add(new Paragraph(label).setFont(bold).setFontSize(7).setFontColor(MUTED).setMarginBottom(2));
        c.add(new Paragraph(value).setFont(regular).setFontSize(9).setFontColor(DARK));
        return c;
    }

    private byte[] loadSignatureBytes(String signatureUrl) throws Exception {
        String path = signatureUrl.startsWith("/") ? signatureUrl.substring(1) : signatureUrl;
        java.io.File file = Paths.get(path).toFile();
        java.awt.image.BufferedImage src = javax.imageio.ImageIO.read(file);
        if (src == null) return java.nio.file.Files.readAllBytes(file.toPath());

        int w = src.getWidth(), h = src.getHeight();
        java.awt.image.BufferedImage result = new java.awt.image.BufferedImage(w, h,
                java.awt.image.BufferedImage.TYPE_INT_ARGB);
        result.getGraphics().drawImage(src, 0, 0, null);

        boolean[][] bg = new boolean[w][h];
        java.util.Queue<int[]> queue = new java.util.LinkedList<>();
        for (int x = 0; x < w; x++) { seedIfLight(result, x, 0, bg, queue); seedIfLight(result, x, h-1, bg, queue); }
        for (int y = 0; y < h; y++) { seedIfLight(result, 0, y, bg, queue); seedIfLight(result, w-1, y, bg, queue); }
        int[] dx = {1,-1,0,0}, dy = {0,0,1,-1};
        while (!queue.isEmpty()) {
            int[] p = queue.poll();
            for (int d = 0; d < 4; d++) {
                int nx = p[0]+dx[d], ny = p[1]+dy[d];
                if (nx>=0 && nx<w && ny>=0 && ny<h && !bg[nx][ny] && isLight(result, nx, ny)) {
                    bg[nx][ny] = true; queue.add(new int[]{nx, ny});
                }
            }
        }
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) if (bg[x][y]) result.setRGB(x, y, 0x00FFFFFF);

        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(result, "PNG", baos);
        return baos.toByteArray();
    }

    private boolean isLight(java.awt.image.BufferedImage img, int x, int y) {
        int rgba = img.getRGB(x, y);
        return ((rgba>>16)&0xFF) > 200 && ((rgba>>8)&0xFF) > 200 && (rgba&0xFF) > 200;
    }

    private void seedIfLight(java.awt.image.BufferedImage img, int x, int y,
                              boolean[][] bg, java.util.Queue<int[]> queue) {
        if (!bg[x][y] && isLight(img, x, y)) { bg[x][y] = true; queue.add(new int[]{x, y}); }
    }
}
