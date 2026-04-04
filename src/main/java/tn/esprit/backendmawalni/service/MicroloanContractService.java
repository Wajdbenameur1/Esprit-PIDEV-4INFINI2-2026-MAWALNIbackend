// tn.esprit.backendmawalni.service/MicroloanContractService.java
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
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.HorizontalAlignment;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.Microloan;
import tn.esprit.backendmawalni.entities.RepaymentScheduleRow;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.LoanStatus;
import tn.esprit.backendmawalni.entities.enums.Role;
import tn.esprit.backendmawalni.repository.MicroloanRepository;
import tn.esprit.backendmawalni.repository.RepaymentScheduleRowRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class MicroloanContractService {

    private final MicroloanRepository            microloanRepository;
    private final RepaymentScheduleRowRepository scheduleRepository;
    private final UserRepository                 userRepository;

    private static final String UPLOAD_DIR = "uploads/";

    // ── Brand colours ────────────────────────────────────────────────────────
    private static final DeviceRgb PRIMARY   = new DeviceRgb(29,  106, 229); // #1D6AE5
    private static final DeviceRgb DARK      = new DeviceRgb(15,  23,  42);  // dark navy
    private static final DeviceRgb MUTED     = new DeviceRgb(91,  106, 132); // #5B6A84
    private static final DeviceRgb LIGHT_BG  = new DeviceRgb(248, 249, 252); // near white
    private static final DeviceRgb GREEN     = new DeviceRgb(22,  163, 74);  // #16A34A
    private static final DeviceRgb BORDER    = new DeviceRgb(226, 232, 240); // light border

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.ENGLISH);

    // ════════════════════════════════════════════════════════════════════════
    // PUBLIC ENTRY POINT
    // ════════════════════════════════════════════════════════════════════════
    public byte[] generateContract(Long loanId) throws Exception {

        Microloan loan = microloanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + loanId));

        if (loan.getStatus() != LoanStatus.DISBURSED)
            throw new IllegalStateException(
                    "Contract is only available for DISBURSED loans. Current status: " + loan.getStatus());

        List<RepaymentScheduleRow> schedule =
                scheduleRepository.findByMicroloanOrderByMonthAsc(loan);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PdfWriter    pdfWriter = new PdfWriter(baos);
        PdfDocument  pdfDoc   = new PdfDocument(pdfWriter);
        Document     doc      = new Document(pdfDoc, PageSize.A4);
        doc.setMargins(40, 50, 40, 50);

        PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);
        PdfFont bold    = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
        PdfFont italic  = PdfFontFactory.createFont(StandardFonts.HELVETICA_OBLIQUE);

        // ── Build document ────────────────────────────────────────────────
        addHeader(doc, bold, regular, loan);
        addDivider(doc);
        addPartiesSection(doc, bold, regular, italic, loan);
        addDivider(doc);
        addLoanTermsSection(doc, bold, regular, loan);
        addDivider(doc);
        addRepaymentSection(doc, bold, regular, loan);
        addDivider(doc);
        addConditionsSection(doc, bold, regular, italic);
        addDivider(doc);
        if (!schedule.isEmpty()) {
            addScheduleTable(doc, bold, regular, italic, loan, schedule);
            addDivider(doc);
        }
        // Find admin for signature
        User admin = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.Admin && u.getSignatureUrl() != null)
                .findFirst().orElse(null);
        addSignatureSection(doc, bold, regular, loan, admin);
        addFooter(doc, italic, loan);

        doc.close();
        return baos.toByteArray();
    }

    // ════════════════════════════════════════════════════════════════════════
    // SECTIONS
    // ════════════════════════════════════════════════════════════════════════

    private void addHeader(Document doc, PdfFont bold, PdfFont regular, Microloan loan) throws Exception {
        // Top bar
        Table topBar = new Table(UnitValue.createPercentArray(new float[]{1}))
                .setWidth(UnitValue.createPercentValue(100))
                .setBackgroundColor(PRIMARY)
                .setBorder(Border.NO_BORDER);

        Cell headerCell = new Cell()
                .setBorder(Border.NO_BORDER)
                .setPadding(20);
        headerCell.add(new Paragraph("MAWALNI MICROFINANCE")
                .setFont(bold).setFontSize(20).setFontColor(ColorConstants.WHITE)
                .setTextAlignment(TextAlignment.CENTER));
        headerCell.add(new Paragraph("MICROLOAN AGREEMENT")
                .setFont(bold).setFontSize(14).setFontColor(new DeviceRgb(186, 230, 253))
                .setTextAlignment(TextAlignment.CENTER).setMarginTop(4));
        topBar.addCell(headerCell);
        doc.add(topBar);

        doc.add(new Paragraph(" ").setFontSize(6));

        // Contract reference row
        Table refRow = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
                .setWidth(UnitValue.createPercentValue(100))
                .setBorder(Border.NO_BORDER);

        Cell leftRef = new Cell().setBorder(Border.NO_BORDER);
        leftRef.add(new Paragraph("Contract No.")
                .setFont(bold).setFontSize(8).setFontColor(MUTED));
        leftRef.add(new Paragraph("MWL-" + String.format("%06d", loan.getLoanId()))
                .setFont(bold).setFontSize(13).setFontColor(PRIMARY));

        Cell rightRef = new Cell().setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.RIGHT);
        rightRef.add(new Paragraph("Date of Issue")
                .setFont(bold).setFontSize(8).setFontColor(MUTED)
                .setTextAlignment(TextAlignment.RIGHT));
        rightRef.add(new Paragraph(LocalDate.now().format(DATE_FMT))
                .setFont(regular).setFontSize(10).setFontColor(DARK)
                .setTextAlignment(TextAlignment.RIGHT));

        refRow.addCell(leftRef);
        refRow.addCell(rightRef);
        doc.add(refRow);
    }

    private void addDivider(Document doc) {
        LineSeparator ls = new LineSeparator(new SolidLine(0.5f));
        ls.setStrokeColor(BORDER);
        ls.setMarginTop(10).setMarginBottom(10);
        doc.add(ls);
    }

    private void addPartiesSection(Document doc, PdfFont bold, PdfFont regular,
                                   PdfFont italic, Microloan loan) throws Exception {
        doc.add(sectionTitle("1. PARTIES TO THE AGREEMENT", bold));

        Table parties = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
                .setWidth(UnitValue.createPercentValue(100))
                .setBorder(Border.NO_BORDER)
                .setMarginTop(6);

        // Lender card
        Cell lender = infoCard(bold, regular);
        lender.add(new Paragraph("THE LENDER")
                .setFont(bold).setFontSize(8).setFontColor(PRIMARY).setMarginBottom(4));
        lender.add(labelValue("Name:",    "Mawalni Microfinance S.A.",   bold, regular));
        lender.add(labelValue("Address:", "Avenue Habib Bourguiba, Tunis", bold, regular));
        lender.add(labelValue("Phone:",   "+216 71 000 000",              bold, regular));
        lender.add(labelValue("Email:",   "contact@mawalni.tn",           bold, regular));
        parties.addCell(lender);

        // Borrower card
        Cell borrower = infoCard(bold, regular);
        borrower.add(new Paragraph("THE BORROWER")
                .setFont(bold).setFontSize(8).setFontColor(GREEN).setMarginBottom(4));
        borrower.add(labelValue("Name:",
                loan.getUser() != null ? loan.getUser().getName() : "—", bold, regular));
        borrower.add(labelValue("Email:",
                loan.getUser() != null ? loan.getUser().getEmail() : "—", bold, regular));
        borrower.add(labelValue("Client ID:",
                loan.getUser() != null ? "USR-" + loan.getUser().getUserId() : "—", bold, regular));
        if (loan.getProject() != null) {
            borrower.add(labelValue("Project:", loan.getProject().getProjectName(), bold, regular));
        }
        parties.addCell(borrower);

        doc.add(parties);

        doc.add(new Paragraph(
                "This Microloan Agreement (the \"Agreement\") is entered into as of " +
                        LocalDate.now().format(DATE_FMT) +
                        ", between the Lender and the Borrower identified above.")
                .setFont(italic).setFontSize(9).setFontColor(MUTED)
                .setMarginTop(8));
    }

    private void addLoanTermsSection(Document doc, PdfFont bold, PdfFont regular,
                                     Microloan loan) throws Exception {
        doc.add(sectionTitle("2. LOAN TERMS", bold));

        // Key metrics grid
        Table grid = new Table(UnitValue.createPercentArray(new float[]{1, 1, 1, 1}))
                .setWidth(UnitValue.createPercentValue(100))
                .setBorder(Border.NO_BORDER)
                .setMarginTop(6);

        grid.addCell(metricCard("Principal Amount",
                String.format("%.2f TND", loan.getAmount()), "Disbursed capital", bold, regular, PRIMARY));
        grid.addCell(metricCard("Interest Rate",
                String.format("%.2f %%", loan.getInterestRate()) + " / year",
                "MDT + 8% spread", bold, regular, new DeviceRgb(234, 88, 12)));
        grid.addCell(metricCard("Duration",
                loan.getDurationMonths() + " months",
                "Repayment period", bold, regular, new DeviceRgb(124, 58, 237)));
        grid.addCell(metricCard("Repayment Method",
                formatMethod(loan.getRepaymentMethod() != null
                        ? loan.getRepaymentMethod().name() : "—"),
                "Chosen by borrower", bold, regular, GREEN));
        doc.add(grid);

        doc.add(new Paragraph(" ").setFontSize(4));

        // Dates row
        Table dates = new Table(UnitValue.createPercentArray(new float[]{1, 1, 1}))
                .setWidth(UnitValue.createPercentValue(100))
                .setBorder(Border.NO_BORDER)
                .setMarginTop(4);

        LocalDate startDate = loan.getRequestDate() != null ? loan.getRequestDate() : LocalDate.now();
        LocalDate endDate   = startDate.plusMonths(loan.getDurationMonths() != null ? loan.getDurationMonths() : 0);

        dates.addCell(dateCard("Request Date", startDate.format(DATE_FMT), bold, regular));
        dates.addCell(dateCard("First Instalment", startDate.plusMonths(1).format(DATE_FMT), bold, regular));
        dates.addCell(dateCard("Final Instalment", endDate.format(DATE_FMT), bold, regular));
        doc.add(dates);

        if (loan.getInsurance() != null) {
            doc.add(new Paragraph(" ").setFontSize(4));
            doc.add(new Paragraph(
                    "\u2713  This loan is covered by insurance policy #INS-" +
                            loan.getInsurance().getInsuranceId() + "  (" +
                            (loan.getInsurance().getStatus() != null ? loan.getInsurance().getStatus().name() : "ACTIVE") + ")")
                    .setFont(bold).setFontSize(9).setFontColor(GREEN)
                    .setBackgroundColor(new DeviceRgb(240, 253, 244))
                    .setPadding(8).setBorderRadius(new com.itextpdf.layout.properties.BorderRadius(4)));
        }
    }

    private void addRepaymentSection(Document doc, PdfFont bold, PdfFont regular,
                                     Microloan loan) throws Exception {
        doc.add(sectionTitle("3. REPAYMENT OBLIGATIONS", bold));

        String methodDesc = switch (loan.getRepaymentMethod() != null
                ? loan.getRepaymentMethod().name() : "CONSTANT_ANNUITY") {
            case "CONSTANT_ANNUITY"   ->
                    "The Borrower agrees to repay the loan through equal monthly instalments (annuities), " +
                            "each comprising both principal and interest, calculated on a declining balance basis.";
            case "CONSTANT_PRINCIPAL" ->
                    "The Borrower agrees to repay a fixed principal portion each month. " +
                            "Total monthly payments will decrease over time as the outstanding balance reduces.";
            case "IN_FINE"            ->
                    "The Borrower agrees to pay only the monthly interest during the loan period and " +
                            "repay the full principal in a single final instalment at maturity.";
            case "DEFERRED"           ->
                    "A grace period applies at the start of the loan during which only interest is payable. " +
                            "Full amortisation instalments commence after the grace period expires.";
            case "EARLY_REPAYMENT"    ->
                    "The Borrower benefits from the right to partially or fully repay the outstanding " +
                            "balance ahead of schedule without penalty.";
            default -> "Repayment terms are as agreed between the parties.";
        };

        doc.add(new Paragraph(methodDesc)
                .setFont(regular).setFontSize(9.5f).setFontColor(DARK)
                .setMarginTop(6).setFixedLeading(14));

        doc.add(new Paragraph(
                "All payments shall be made in Tunisian Dinar (TND) on or before the due date " +
                        "of each instalment. Late payments may incur a penalty of 2% per month on the " +
                        "overdue amount. Payments shall be directed to the Lender's designated account.")
                .setFont(regular).setFontSize(9.5f).setFontColor(DARK)
                .setMarginTop(6).setFixedLeading(14));
    }

    private void addConditionsSection(Document doc, PdfFont bold, PdfFont regular,
                                      PdfFont italic) throws Exception {
        doc.add(sectionTitle("4. GENERAL CONDITIONS", bold));

        String[][] conditions = {
                {"Governing Law",
                        "This Agreement shall be governed by and construed in accordance with the laws of " +
                                "the Republic of Tunisia and applicable microfinance regulations."},
                {"Default",
                        "Failure to make two (2) consecutive monthly payments shall constitute an event of " +
                                "default. Upon default, the full outstanding balance shall become immediately due and payable."},
                {"Confidentiality",
                        "Both parties agree to maintain the confidentiality of all terms of this Agreement " +
                                "and not to disclose them to third parties without prior written consent."},
                {"Amendments",
                        "Any modification to this Agreement must be made in writing and signed by both parties. " +
                                "Oral modifications shall have no legal effect."},
                {"Insurance",
                        "If an insurance policy is attached to this loan, the Borrower acknowledges that " +
                                "coverage terms are governed by the separate insurance contract issued alongside this Agreement."},
        };

        for (int i = 0; i < conditions.length; i++) {
            Table row = new Table(UnitValue.createPercentArray(new float[]{0.15f, 2.85f}))
                    .setWidth(UnitValue.createPercentValue(100))
                    .setBorder(Border.NO_BORDER)
                    .setMarginTop(i == 0 ? 6 : 3);

            Cell bullet = new Cell().setBorder(Border.NO_BORDER).setPaddingTop(1);
            bullet.add(new Paragraph((i + 1) + ".")
                    .setFont(bold).setFontSize(9).setFontColor(PRIMARY));

            Cell content = new Cell().setBorder(Border.NO_BORDER);
            content.add(new Paragraph(conditions[i][0])
                    .setFont(bold).setFontSize(9).setFontColor(DARK).setMarginBottom(1));
            content.add(new Paragraph(conditions[i][1])
                    .setFont(regular).setFontSize(8.5f).setFontColor(MUTED).setFixedLeading(13));

            row.addCell(bullet);
            row.addCell(content);
            doc.add(row);
        }
    }

    private void addScheduleTable(Document doc, PdfFont bold, PdfFont regular, PdfFont italic,
                                  Microloan loan, List<RepaymentScheduleRow> schedule) throws Exception {
        doc.add(sectionTitle("5. AMORTISATION SCHEDULE", bold));

        doc.add(new Paragraph("The following schedule details each monthly instalment for the duration of the loan.")
                .setFont(regular).setFontSize(9).setFontColor(MUTED).setMarginTop(4));

        // Only show first 24 months in contract (+ summary note if more)
        int maxRows = Math.min(schedule.size(), 24);
        boolean truncated = schedule.size() > 24;

        Table table = new Table(UnitValue.createPercentArray(new float[]{0.7f, 1.5f, 1.5f, 1.5f, 1.5f}))
                .setWidth(UnitValue.createPercentValue(100))
                .setMarginTop(8)
                .setBorder(Border.NO_BORDER);

        // Header row
        String[] headers = {"Month", "Principal (TND)", "Interest (TND)", "Payment (TND)", "Balance (TND)"};
        for (String h : headers) {
            table.addHeaderCell(new Cell()
                    .setBackgroundColor(PRIMARY)
                    .setBorder(Border.NO_BORDER)
                    .setPadding(6)
                    .add(new Paragraph(h)
                            .setFont(bold).setFontSize(8)
                            .setFontColor(ColorConstants.WHITE)
                            .setTextAlignment(TextAlignment.CENTER)));
        }

        // Data rows
        for (int idx = 0; idx < maxRows; idx++) {
            RepaymentScheduleRow row = schedule.get(idx);
            boolean even = (idx % 2 == 0);
            DeviceRgb rowBg = even ? LIGHT_BG : new DeviceRgb(255, 255, 255);

            addScheduleCell(table, String.valueOf(row.getMonth()),    bold,    8, rowBg, TextAlignment.CENTER, PRIMARY);
            addScheduleCell(table, fmt(row.getPrincipal()),           regular, 8, rowBg, TextAlignment.RIGHT,  DARK);
            addScheduleCell(table, fmt(row.getInterest()),            regular, 8, rowBg, TextAlignment.RIGHT,  new DeviceRgb(220, 38, 38));
            addScheduleCell(table, fmt(row.getTotal()),               bold,    8, rowBg, TextAlignment.RIGHT,  DARK);
            addScheduleCell(table, fmt(row.getBalance()),             regular, 8, rowBg, TextAlignment.RIGHT,  MUTED);
        }

        // Totals footer
        double totalPrincipal = schedule.stream().mapToDouble(RepaymentScheduleRow::getPrincipal).sum();
        double totalInterest  = schedule.stream().mapToDouble(RepaymentScheduleRow::getInterest).sum();
        double totalCost      = schedule.stream().mapToDouble(RepaymentScheduleRow::getTotal).sum();

        addScheduleCell(table, "TOTAL",          bold, 8.5f, new DeviceRgb(241,245,249), TextAlignment.CENTER, DARK);
        addScheduleCell(table, fmt(totalPrincipal), bold, 8.5f, new DeviceRgb(241,245,249), TextAlignment.RIGHT, PRIMARY);
        addScheduleCell(table, fmt(totalInterest),  bold, 8.5f, new DeviceRgb(241,245,249), TextAlignment.RIGHT, new DeviceRgb(220,38,38));
        addScheduleCell(table, fmt(totalCost),      bold, 8.5f, new DeviceRgb(241,245,249), TextAlignment.RIGHT, GREEN);
        addScheduleCell(table, "—",                 bold, 8.5f, new DeviceRgb(241,245,249), TextAlignment.RIGHT, MUTED);

        doc.add(table);

        if (truncated) {
            doc.add(new Paragraph(
                    "* Only the first 24 instalments are shown above. The complete " +
                            schedule.size() + "-month schedule is available in your Mawalni client portal.")
                    .setFont(italic).setFontSize(8).setFontColor(MUTED)
                    .setMarginTop(4));
        }
    }

    private void addSignatureSection(Document doc, PdfFont bold, PdfFont regular,
                                     Microloan loan, User admin) throws Exception {
        doc.add(sectionTitle("6. SIGNATURES", bold));

        doc.add(new Paragraph(
                "By proceeding with the loan disbursement on the Mawalni platform, both parties " +
                        "acknowledge having read, understood and agreed to all terms of this Agreement. " +
                        "Electronic acceptance constitutes a legally binding signature under Tunisian law.")
                .setFont(regular).setFontSize(9).setFontColor(MUTED)
                .setMarginTop(6).setFixedLeading(13));

        doc.add(new Paragraph(" ").setFontSize(10));

        Table sig = new Table(UnitValue.createPercentArray(new float[]{1, 0.2f, 1}))
                .setWidth(UnitValue.createPercentValue(100))
                .setBorder(Border.NO_BORDER)
                .setMarginTop(6);

        // ── Lender (admin) signature ──────────────────────────────────────
        Cell lenderSig = new Cell().setBorder(Border.NO_BORDER);
        lenderSig.add(new Paragraph("FOR THE LENDER")
                .setFont(bold).setFontSize(8).setFontColor(PRIMARY).setMarginBottom(2));
        lenderSig.add(new Paragraph("Mawalni Microfinance S.A.")
                .setFont(bold).setFontSize(9).setFontColor(DARK));

        if (admin != null && admin.getSignatureUrl() != null) {
            try {
                byte[] imgBytes = loadSignatureBytes(admin.getSignatureUrl());
                Image sigImg = new Image(ImageDataFactory.create(imgBytes))
                        .setMaxWidth(140).setMaxHeight(60).setMarginTop(4).setMarginBottom(4);
                lenderSig.add(sigImg);
            } catch (Exception e) {
                lenderSig.add(new Paragraph(" ").setFontSize(20));
            }
        } else {
            lenderSig.add(new Paragraph(" ").setFontSize(20));
        }

        lenderSig.add(new Paragraph("_________________________________")
                .setFont(regular).setFontSize(9).setFontColor(MUTED));
        lenderSig.add(new Paragraph(admin != null && admin.getName() != null ? admin.getName() : "Authorised Representative")
                .setFont(regular).setFontSize(8).setFontColor(MUTED));
        lenderSig.add(new Paragraph("Date: " + LocalDate.now().format(DATE_FMT))
                .setFont(regular).setFontSize(8).setFontColor(MUTED).setMarginTop(4));

        Cell spacer = new Cell().setBorder(Border.NO_BORDER);

        // ── Borrower (client) signature ───────────────────────────────────
        Cell borrowerSig = new Cell().setBorder(Border.NO_BORDER);
        borrowerSig.add(new Paragraph("FOR THE BORROWER")
                .setFont(bold).setFontSize(8).setFontColor(GREEN).setMarginBottom(2));
        borrowerSig.add(new Paragraph(loan.getUser() != null ? loan.getUser().getName() : "—")
                .setFont(bold).setFontSize(9).setFontColor(DARK));

        User client = loan.getUser();
        if (client != null && client.getSignatureUrl() != null) {
            try {
                byte[] imgBytes = loadSignatureBytes(client.getSignatureUrl());
                Image sigImg = new Image(ImageDataFactory.create(imgBytes))
                        .setMaxWidth(140).setMaxHeight(60).setMarginTop(4).setMarginBottom(4);
                borrowerSig.add(sigImg);
            } catch (Exception e) {
                borrowerSig.add(new Paragraph(" ").setFontSize(20));
            }
        } else {
            borrowerSig.add(new Paragraph(" ").setFontSize(20));
        }

        borrowerSig.add(new Paragraph("_________________________________")
                .setFont(regular).setFontSize(9).setFontColor(MUTED));
        borrowerSig.add(new Paragraph("Borrower Signature")
                .setFont(regular).setFontSize(8).setFontColor(MUTED));
        borrowerSig.add(new Paragraph("Date: " + LocalDate.now().format(DATE_FMT))
                .setFont(regular).setFontSize(8).setFontColor(MUTED).setMarginTop(4));

        sig.addCell(lenderSig);
        sig.addCell(spacer);
        sig.addCell(borrowerSig);
        doc.add(sig);
    }

    /** Load signature image bytes with background removed (white/light pixels → transparent). */
    private byte[] loadSignatureBytes(String signatureUrl) throws Exception {
        String path = signatureUrl.startsWith("/") ? signatureUrl.substring(1) : signatureUrl;
        java.io.File file = Paths.get(path).toFile();

        java.awt.image.BufferedImage src = javax.imageio.ImageIO.read(file);
        if (src == null) return Files.readAllBytes(file.toPath());

        int w = src.getWidth(), h = src.getHeight();

        // Work in ARGB
        java.awt.image.BufferedImage result = new java.awt.image.BufferedImage(w, h,
                java.awt.image.BufferedImage.TYPE_INT_ARGB);
        result.getGraphics().drawImage(src, 0, 0, null);

        // ── Step 1: flood-fill from all 4 corners to mark background pixels ──
        boolean[][] bg = new boolean[w][h];
        java.util.Queue<int[]> queue = new java.util.LinkedList<>();

        // Seed from every border pixel that is "light"
        for (int x = 0; x < w; x++) { seedIfLight(result, x, 0,   bg, queue); seedIfLight(result, x, h-1, bg, queue); }
        for (int y = 0; y < h; y++) { seedIfLight(result, 0, y,   bg, queue); seedIfLight(result, w-1, y, bg, queue); }

        // BFS flood fill
        int[] dx = {1,-1,0,0};
        int[] dy = {0,0,1,-1};
        while (!queue.isEmpty()) {
            int[] p = queue.poll();
            int px = p[0], py = p[1];
            for (int d = 0; d < 4; d++) {
                int nx = px + dx[d], ny = py + dy[d];
                if (nx >= 0 && nx < w && ny >= 0 && ny < h && !bg[nx][ny] && isLight(result, nx, ny)) {
                    bg[nx][ny] = true;
                    queue.add(new int[]{nx, ny});
                }
            }
        }

        // ── Step 2: make background pixels transparent ────────────────────────
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (bg[x][y]) result.setRGB(x, y, 0x00FFFFFF);
            }
        }

        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(result, "PNG", baos);
        return baos.toByteArray();
    }

    /** Returns true if the pixel at (x,y) is considered background (light/white). */
    private boolean isLight(java.awt.image.BufferedImage img, int x, int y) {
        int rgba = img.getRGB(x, y);
        int r = (rgba >> 16) & 0xFF;
        int g = (rgba >>  8) & 0xFF;
        int b =  rgba        & 0xFF;
        // Brightness > 200 on all channels = background
        return r > 200 && g > 200 && b > 200;
    }

    private void seedIfLight(java.awt.image.BufferedImage img, int x, int y,
                              boolean[][] bg, java.util.Queue<int[]> queue) {
        if (!bg[x][y] && isLight(img, x, y)) {
            bg[x][y] = true;
            queue.add(new int[]{x, y});
        }
    }

    private void addFooter(Document doc, PdfFont italic, Microloan loan) throws Exception {
        doc.add(new Paragraph(" ").setFontSize(6));
        LineSeparator ls = new LineSeparator(new SolidLine(0.3f));
        ls.setStrokeColor(BORDER);
        doc.add(ls);

        doc.add(new Paragraph(
                "Mawalni Microfinance S.A.  |  Contract MWL-" + String.format("%06d", loan.getLoanId()) +
                        "  |  Generated on " + LocalDate.now().format(DATE_FMT) +
                        "  |  This document is auto-generated and legally binding.")
                .setFont(italic).setFontSize(7.5f).setFontColor(MUTED)
                .setTextAlignment(TextAlignment.CENTER).setMarginTop(6));
    }

    // ════════════════════════════════════════════════════════════════════════
    // HELPERS
    // ════════════════════════════════════════════════════════════════════════

    private Paragraph sectionTitle(String text, PdfFont bold) throws Exception {
        return new Paragraph(text)
                .setFont(bold).setFontSize(10).setFontColor(PRIMARY)
                .setMarginTop(8).setMarginBottom(4);
    }

    private Cell infoCard(PdfFont bold, PdfFont regular) {
        return new Cell()
                .setBorder(new SolidBorder(BORDER, 0.5f))
                .setBackgroundColor(LIGHT_BG)
                .setBorderRadius(new com.itextpdf.layout.properties.BorderRadius(4))
                .setPadding(10)
                .setMargin(3);
    }

    private Paragraph labelValue(String label, String value, PdfFont bold, PdfFont regular) throws Exception {
        Paragraph p = new Paragraph();
        p.add(new Text(label + " ").setFont(bold).setFontSize(8).setFontColor(MUTED));
        p.add(new Text(value).setFont(regular).setFontSize(8.5f).setFontColor(DARK));
        p.setMarginBottom(2);
        return p;
    }

    private Cell metricCard(String label, String value, String note,
                            PdfFont bold, PdfFont regular, DeviceRgb accent) {
        Cell c = new Cell()
                .setBorder(new SolidBorder(BORDER, 0.5f))
                .setBackgroundColor(LIGHT_BG)
                .setBorderRadius(new com.itextpdf.layout.properties.BorderRadius(4))
                .setPadding(10)
                .setMargin(3)
                .setTextAlignment(TextAlignment.CENTER);
        try {
            c.add(new Paragraph(label)
                    .setFont(bold).setFontSize(7.5f).setFontColor(MUTED).setMarginBottom(2));
            c.add(new Paragraph(value)
                    .setFont(bold).setFontSize(10).setFontColor(accent).setMarginBottom(1));
            c.add(new Paragraph(note)
                    .setFont(regular).setFontSize(7f).setFontColor(MUTED));
        } catch (Exception ignored) {}
        return c;
    }

    private Cell dateCard(String label, String value, PdfFont bold, PdfFont regular) {
        Cell c = new Cell()
                .setBorder(new SolidBorder(BORDER, 0.5f))
                .setBorderRadius(new com.itextpdf.layout.properties.BorderRadius(4))
                .setPadding(8)
                .setMargin(3)
                .setTextAlignment(TextAlignment.CENTER);
        try {
            c.add(new Paragraph(label)
                    .setFont(bold).setFontSize(7.5f).setFontColor(MUTED).setMarginBottom(2));
            c.add(new Paragraph(value)
                    .setFont(bold).setFontSize(9).setFontColor(DARK));
        } catch (Exception ignored) {}
        return c;
    }

    private void addScheduleCell(Table table, String text, PdfFont font, float size,
                                 DeviceRgb bg, TextAlignment align, DeviceRgb color) throws Exception {
        table.addCell(new Cell()
                .setBackgroundColor(bg)
                .setBorder(new SolidBorder(BORDER, 0.3f))
                .setPaddingTop(4).setPaddingBottom(4).setPaddingLeft(6).setPaddingRight(6)
                .add(new Paragraph(text)
                        .setFont(font).setFontSize(size)
                        .setFontColor(color)
                        .setTextAlignment(align)));
    }

    private String formatMethod(String method) {
        return switch (method) {
            case "CONSTANT_ANNUITY"   -> "Constant Annuity";
            case "CONSTANT_PRINCIPAL" -> "Constant Principal";
            case "IN_FINE"            -> "In Fine";
            case "DEFERRED"           -> "Deferred";
            case "EARLY_REPAYMENT"    -> "Early Repayment";
            default -> method;
        };
    }

    private String fmt(double n) {
        return String.format(Locale.ENGLISH, "%,.2f", n);
    }
}