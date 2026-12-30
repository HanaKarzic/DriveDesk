package ba.unze.drivedesk.drivedesk.util;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Generator i renderer zvaničnih A4 PDF dokumenata koristeći Apache PDFBox 3.x.
 * Podržava bosanska slova (čćžšđ) putem sistemskih TTF fontova uz automatski fallback.
 */
public final class PdfDocumentGenerator {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private static final float PAGE_W = PDRectangle.A4.getWidth();   // 595 pt
    private static final float PAGE_H = PDRectangle.A4.getHeight();  // 842 pt
    private static final float MARGIN_X = 42f;
    private static final float CONTENT_W = PAGE_W - MARGIN_X * 2f;
    private static final float BOTTOM_LIMIT = 58f;

    private static final Color INDIGO_DARK = new Color(30, 27, 75);      // #1E1B4B
    private static final Color INDIGO_ACCENT = new Color(79, 70, 229);   // #4F46E5
    private static final Color INDIGO_SOFT_TEXT = new Color(224, 231, 255);
    private static final Color INDIGO_MUTED = new Color(199, 210, 254);
    private static final Color SLATE_900 = new Color(15, 23, 42);
    private static final Color SLATE_700 = new Color(51, 65, 85);
    private static final Color SLATE_500 = new Color(100, 116, 139);
    private static final Color SLATE_200 = new Color(226, 232, 240);
    private static final Color SLATE_300 = new Color(203, 213, 225);
    private static final Color SURFACE_ALT = new Color(248, 250, 252);
    private static final Color INDIGO_CALLOUT = new Color(238, 242, 255);

    private static final String[] REGULAR_FONT_CANDIDATES = {
            "C:\\Windows\\Fonts\\arial.ttf",
            "C:\\Windows\\Fonts\\segoeui.ttf",
            "C:\\Windows\\Fonts\\calibri.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
            "/usr/share/fonts/truetype/freefont/FreeSans.ttf",
            "/System/Library/Fonts/Supplemental/Arial.ttf",
            "/Library/Fonts/Arial.ttf"
    };

    private static final String[] BOLD_FONT_CANDIDATES = {
            "C:\\Windows\\Fonts\\arialbd.ttf",
            "C:\\Windows\\Fonts\\segoeuib.ttf",
            "C:\\Windows\\Fonts\\calibrib.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
            "/usr/share/fonts/truetype/freefont/FreeSansBold.ttf",
            "/System/Library/Fonts/Supplemental/Arial Bold.ttf",
            "/Library/Fonts/Arial Bold.ttf"
    };

    private PdfDocumentGenerator() {
    }

    /**
     * 1. Pravilnik o načinu i uslovima organizovanja ispita za vozača motornih vozila (BiH)
     */
    public static byte[] buildRulebookBiH(LocalDate date) {
        List<String> lines = List.of(
                "ČLAN 1. (Predmet i primjena pravilnika)",
                "Ovim pravilnikom uređuju se uslovi, način organizovanja, polaganja i ocjenjivanja ispita za vozača motornih vozila kategorija A, B, C i D na teritoriji Bosne i Hercegovine, u skladu sa važećim državnim i kantonalnim propisima o sigurnosti saobraćaja.",
                "",
                "ČLAN 2. (Uslovi za pristupanje ispitu iz poznavanja propisa)",
                "Kandidat može pristupiti polaganju teorijskog dijela ispita iz poznavanja propisa o sigurnosti saobraćaja ukoliko je:",
                "  - Navršio propisane godine života za traženu kategoriju vozila;",
                "  - Dostavio važeće ljekarsko uvjerenje o duševnoj i tjelesnoj sposobnosti (ne starije od 12 mjeseci za A/B, odnosno 6 mjeseci za C/D);",
                "  - Završio teorijsku nastavu u trajanju od najmanje 28 nastavnih časova u ovlaštenoj autoškoli;",
                "  - Priložio kopiju lične karte, CIPS potvrdu prebivališta i dokaz o uplati ispitne takse.",
                "",
                "ČLAN 3. (Ispit iz pružanja prve pomoći)",
                "1) Prije pristupanja praktičnom dijelu vozačkog ispita, kandidat je dužan završiti obuku i položiti ispit iz pružanja prve pomoći licima povrijeđenim u saobraćajnoj nezgodi u organizaciji Crvenog križa BiH.",
                "2) Potvrda o položenom ispitu iz prve pomoći trajno se evidentira u dosijeu kandidata.",
                "",
                "ČLAN 4. (Praktični dio ispita iz upravljanja motornim vozilom)",
                "1) Pravo izlaska na praktični ispit stiče kandidat koji je položio teorijski ispit i prvu pomoć te završio praktičnu obuku:",
                "  - B kategorija: minimalno 35 nastavnih časova (poligon + gradska vožnja);",
                "  - A / A1 kategorija: minimalno 15 do 20 nastavnih časova;",
                "  - C / C1 / D kategorija: prema programu nadogradnje kategorije.",
                "2) Praktični ispit provodi se na uređenom poligonu i u javnom saobraćaju pred ovlaštenom komisijom u trajanju od najmanje 35 minuta.",
                "",
                "ČLAN 5. (Bodovanje i kriteriji prolaznosti)",
                "1) Teorijski ispit (test poznavanja propisa):",
                "  - Test sadrži 40 pitanja (propisi, saobraćajni znakovi, raskrsnice);",
                "  - Ukupan zbir iznosi 120 bodova; za prolaznost je potrebno najmanje 108 bodova (90% tačnih odgovora);",
                "  - Pogrešno rješenje saobraćajne raskrsnice nosi -5 bodova.",
                "2) Praktični ispit (upravljanje motornim vozilom):",
                "  - Eliminatorne greške: prolazak kroz crveno svjetlo, oduzimanje prava prvenstva prolaza, ugrožavanje pješaka, prelazak preko pune uzdužne linije ili nezaustavljanje na znak STOP.",
                "",
                "ČLAN 6. (Ponovni izlazak i rokovi važenja)",
                "1) Kandidat koji ne položi dio ispita može ponovo pristupiti polaganju nakon isteka roka od najmanje 7 dana.",
                "2) Položeni teorijski dio ispita važi najduže 12 mjeseci od dana polaganja."
        );
        return createMultiPagePdf(
                "PRAVILNIK O NAČINU I USLOVIMA ORGANIZOVANJA ISPITA ZA VOZAČA (BiH)",
                "Službeni normativni okvir za polaganje vozačkih ispita u Bosni i Hercegovini",
                date,
                lines
        );
    }

    /**
     * 2. Zakon o osnovama sigurnosti saobraćaja na putevima u BiH (ZOOBS) - Izvod za kandidate
     */
    public static byte[] buildZoobsExtractBiH(LocalDate date) {
        List<String> lines = List.of(
                "POGLAVLJE I - OPŠTA PRAVILA I OGRANIČENJA BRZINE U BiH",
                "Na putevima u Bosni i Hercegovini važe sljedeća opšta ograničenja brzine (ako znakom nije drugačije određeno):",
                "Vrsta puta | Opšte ograničenje | Mladi vozači | Napomena",
                "Naseljeno mjesto | 50 km/h | 50 km/h | Zona škole i pješačka zona max. 30 km/h",
                "Put van naselja | 80 km/h | 80 km/h | Prilagoditi brzinu stanju kolovoza",
                "Brza cesta | 100 km/h | 90 km/h | Put rezervisan za motorna vozila",
                "Autoput | 130 km/h | 120 km/h | Minimalna brzina kretanja 40 km/h",
                "",
                "POGLAVLJE II - OGRANIČENJA ZA MLADE VOZAČE (POČETNIKE)",
                "Osoba koja je prvi put stekla vozačku dozvolu B kategorije u trajanju od 2 godine smatra se mladim vozačem:",
                "  - Obavezno isticanje propisanog znaka 'P' na prednjem i zadnjem vjetrobranskom staklu;",
                "  - Apsolutna zabrana alkohola u krvi: 0,0 g/kg (nulta tolerancija);",
                "  - Za vozače mlađe od 21 godine zabrana upravljanja od 23:00 do 05:00 sati bez pratnje iskusnog vozača (25+ godina i min. 3 godine dozvole).",
                "",
                "POGLAVLJE III - OBAVEZNA OPREMA U VOZILU",
                "Svako putničko motorno vozilo (B kategorija) mora posjedovati:",
                "  - Rezervni točak ili originalni set za brzu popravku gume;",
                "  - Homologirani sigurnosni trokut za označavanje zaustavljenog vozila;",
                "  - Reflektirajući prsluk u kabini vozila;",
                "  - Kutiju prve pomoći sa važećim rokom trajanja sterilnog materijala;",
                "  - Sajlu ili krutu polugu za vuču vozila;",
                "  - Zimsku opremu u periodu od 01. novembra do 01. aprila.",
                "",
                "POGLAVLJE IV - KAZNENI BODOVI I ZAŠTITNE MJERE",
                "1) Za teže prekršaje (prekoračenje brzine, crveno svjetlo, alkohol, mobitel bez hands-free) izriču se 1 do 4 kaznena boda.",
                "2) Sa 7 kaznenih bodova u roku od 12 mjeseci vozač se upućuje na obavezno predavanje o posljedicama saobraćajnih nezgoda.",
                "3) Sa 10 kaznenih bodova vozačka dozvola se oduzima uz ponovnu provjeru poznavanja propisa.",
                "4) Vezanje sigurnosnog pojasa na svim sjedištima i uključena kratka/dnevna svjetla tokom cijelog dana su obavezni."
        );
        return createMultiPagePdf(
                "ZAKON O OSNOVAMA SIGURNOSTI SAOBRAĆAJA U BiH (ZOOBS) - IZVOD",
                "Pregled najvažnijih pravila, ograničenja brzine, opreme i kaznenih odredbi",
                date,
                lines
        );
    }

    /**
     * 3. Prijava za polaganje vozačkog ispita - Obrazac BiH
     */
    public static byte[] buildExamApplicationForm(LocalDate date) {
        List<String> lines = List.of(
                "1. LIČNI PODACI KANDIDATA",
                "Ime i prezime kandidata : ____________________________________________",
                "Ime jednog roditelja    : ____________________________________________",
                "JMBG (13 cifara)        : [ _ _ _ _ _ _ _ _ _ _ _ _ _ ]",
                "Datum i mjesto rođenja  : ____.____.________.  Općina: _______________",
                "Adresa prebivališta     : ____________________________________________",
                "Kontakt telefon / Email : _____________________ / ____________________",
                "",
                "2. KATEGORIJA I VRSTA ISPITA",
                "Kategorija vozila:  [ ] A   [ ] A1   [ ] B   [ ] C1   [ ] C   [ ] D",
                "Prijavljujem ispit iz:",
                "  - [ ] Poznavanja propisa o sigurnosti saobraćaja (Teorijski dio)",
                "  - [ ] Pružanja prve pomoći povrijeđenima u saobraćajnoj nezgodi",
                "  - [ ] Upravljanja motornim vozilom (Praktični dio - poligon i grad)",
                "Izlazak na ispit:   [ ] Prvi izlazak   [ ] Ponovni izlazak (br. ____)",
                "",
                "3. EVIDENCIJA OBUKE I OBAVEZNA DOKUMENTACIJA",
                "Naziv autoškole               : Autoškola DriveDesk BiH",
                "Broj potvrde o završenoj obuci: __________________ Datum: ____________",
                "Ljekarsko uvjerenje broj      : __________________ Važi do: __________",
                "Potvrda Crvenog križa (1.pomoć): __________________ Datum: ___________",
                "Dokaz o uplati ispitne takse  : [ ] Priloženo   Iznos: _________ KM",
                "",
                "4. IZJAVA KANDIDATA I OVJERA AUTOŠKOLE",
                "Pod punom moralnom i materijalnom odgovornošću izjavljujem da su svi navedeni podaci tačni te da nema zakonskih smetnji za polaganje.",
                "",
                "Datum prijave: ____.____.2026. god.     Potpis kandidata: ________________",
                "M.P. (Pečat autoškole)                  Ovlaštena osoba: _________________"
        );
        return createMultiPagePdf(
                "PRIJAVA ZA POLAGANJE VOZAČKOG ISPITA - OBRAZAC BiH",
                "Zvanični obrazac prijave kandidata za ispitni centar u Bosni i Hercegovini",
                date,
                lines
        );
    }

    /**
     * 4. Evidencioni karton praktične obuke kandidata (35 časova)
     */
    public static byte[] buildTrainingLogPdf(LocalDate date) {
        List<String> lines = new ArrayList<>();
        lines.add("1. PODACI O KANDIDATU, VOZILU I INSTRUKTORU");
        lines.add("Autoškola: DriveDesk d.o.o. BiH          Školska godina: 2026.");
        lines.add("Kandidat  : ___________________________   JMBG: _______________________");
        lines.add("Instruktor: ___________________________   Kategorija: [ B ]  Vozilo: ____");
        lines.add("");
        lines.add("2. EVIDENCIJA NASTAVNIH ČASOVA PRAKTIČNE VOŽNJE (1 - 35)");
        lines.add("Br. | Datum | Km | Nastavna jedinica / Ruta | Ocjena");
        String[] topics = {
                "Upoznavanje vozila i polazak",
                "Poligon - pravolinijsko kretanje",
                "Poligon - parkiranje bočno",
                "Poligon - parkiranje u garažu",
                "Poligon - polukružno okretanje",
                "Grad - mirnije ulice",
                "Grad - promjena stepena prenosa",
                "Grad - raskrsnice bez semafora",
                "Grad - semaforizirane raskrsnice",
                "Grad - prestrojavanje",
                "Grad - kružni tokovi",
                "Grad - jednosmjerne ulice",
                "Grad - gust saobraćaj (špic)",
                "Grad - zaustavljanje i parkiranje",
                "Grad - vožnja unazad i nagib",
                "Vangradska cesta - preticanje",
                "Vangradska cesta - krivine",
                "Brza cesta / priključivanje",
                "Noćna vožnja i duga svjetla",
                "Vožnja u uslovima kiše/magle",
                "Eko i defanzivna vožnja",
                "Samostalno praćenje znakova",
                "Kompleksne raskrsnice i tramvaj",
                "Ponavljanje poligona - paket",
                "Simulacija ispitne rute I",
                "Simulacija ispitne rute II",
                "Ispravljanje uočenih grešaka",
                "Gradska ruta - zona centra",
                "Parkiranje između vozila",
                "Polazak pod ručnom na usponu",
                "Reakcija na pješake i bicikliste",
                "Brza procjena prvenstva prolaza",
                "Simulacija ispitne rute III",
                "Generalna proba prije ispita",
                "Završna provjera spremnosti"
        };
        for (int i = 0; i < topics.length; i++) {
            String num = String.format("%02d", i + 1);
            lines.add(num + " | __.__.2026 | ___ | " + topics[i] + " | _____");
        }
        lines.add("");
        lines.add("3. ZAVRŠNA PROCJENA SPREMNOSTI");
        lines.add("Ukupno realizovano: ____ / 35 časova    Ukupna kilometraža: _________ km");
        lines.add("Ocjena spremnosti kandidata za ispit: [ ] Spreman/na   [ ] Dodatni časovi");
        lines.add("Potpis instruktora: ___________________  Potpis kandidata: _____________");

        return createMultiPagePdf(
                "EVIDENCIONI KARTON PRAKTIČNE OBUKE KANDIDATA (35 ČASOVA)",
                "Knjiga evidencije praktične nastave upravljanja motornim vozilom",
                date,
                lines
        );
    }

    /**
     * Sačuvan kompatibilni alias za ranije pozive/testove.
     */
    public static byte[] buildMedicalAndFirstAidGuide(LocalDate date) {
        return buildZoobsExtractBiH(date);
    }

    public static byte[] buildGenericDocumentPdf(String title, String subtitle, String description, LocalDate date) {
        List<String> lines = new ArrayList<>();
        lines.add("1. OPIS I PODACI DOKUMENTA");
        if (description != null && !description.isBlank()) {
            lines.add(description.trim());
            lines.add("");
        }
        lines.add("Ovaj dokument je pohranjen u DriveDesk sistemu za upravljanje autoškolom.");
        lines.add("Datum izdavanja / arhiviranja: " + (date != null ? date.format(DATE_FMT) : LocalDate.now().format(DATE_FMT)));
        return createMultiPagePdf(
                title == null || title.isBlank() ? "DRIVEDESK DOKUMENT" : title,
                subtitle == null || subtitle.isBlank() ? "DriveDesk Autoškola - Bosna i Hercegovina" : subtitle,
                date,
                lines
        );
    }

    public static byte[] createPdf(String title, String subtitle, LocalDate date, List<String> bodyLines) {
        return createMultiPagePdf(title, subtitle, date, bodyLines);
    }

    /**
     * Generiše višestranični izvršni A4 PDF dokument koristeći Apache PDFBox 3.x.
     */
    public static byte[] createMultiPagePdf(String title, String subtitle, LocalDate date, List<String> bodyLines) {
        LocalDate effectiveDate = date == null ? LocalDate.now() : date;
        String safeTitleText = (title == null || title.isBlank()) ? "DRIVEDESK DOKUMENT" : title.trim();
        String safeSubtitleText = (subtitle == null || subtitle.isBlank())
                ? "Autoškola DriveDesk · Bosna i Hercegovina"
                : subtitle.trim();
        List<String> safeBody = bodyLines == null ? List.of() : bodyLines;

        try (PDDocument document = new PDDocument()) {
            document.setVersion(1.4f);
            FontBundle fonts = resolveFonts(document);

            List<PDPage> pages = new ArrayList<>();
            PDPage currentPage = new PDPage(PDRectangle.A4);
            document.addPage(currentPage);
            pages.add(currentPage);

            PDPageContentStream cs = new PDPageContentStream(document, currentPage);
            float y = drawFirstPageHeader(cs, fonts, safeTitleText, safeSubtitleText, effectiveDate);

            int idx = 0;
            while (idx < safeBody.size()) {
                String raw = safeBody.get(idx);
                String line = raw == null ? "" : raw;

                // Group consecutive pipe-delimited rows as a structured PDF table
                if (isTableRow(line)) {
                    List<String[]> tableRows = new ArrayList<>();
                    while (idx < safeBody.size() && isTableRow(safeBody.get(idx))) {
                        tableRows.add(splitTableCells(safeBody.get(idx)));
                        idx++;
                    }
                    if (!tableRows.isEmpty()) {
                        String[] headers = tableRows.get(0);
                        List<String[]> dataRows = tableRows.size() > 1 ? tableRows.subList(1, tableRows.size()) : List.of();
                        float[] colWidths = computeTableColWidths(headers, dataRows);

                        if (y - 60f < BOTTOM_LIMIT) {
                            cs.close();
                            currentPage = new PDPage(PDRectangle.A4);
                            document.addPage(currentPage);
                            pages.add(currentPage);
                            cs = new PDPageContentStream(document, currentPage);
                            y = drawContinuationHeader(cs, fonts, safeTitleText, effectiveDate);
                        }

                        y = drawTableHeaderRow(cs, fonts, headers, colWidths, y);
                        for (int r = 0; r < dataRows.size(); r++) {
                            if (y - 20f < BOTTOM_LIMIT) {
                                cs.close();
                                currentPage = new PDPage(PDRectangle.A4);
                                document.addPage(currentPage);
                                pages.add(currentPage);
                                cs = new PDPageContentStream(document, currentPage);
                                y = drawContinuationHeader(cs, fonts, safeTitleText, effectiveDate);
                                y = drawTableHeaderRow(cs, fonts, headers, colWidths, y);
                            }
                            y = drawTableDataRow(cs, fonts, dataRows.get(r), colWidths, y, r % 2 == 1);
                        }
                        y -= 10f;
                    }
                    continue;
                }

                idx++;

                if (line.isBlank()) {
                    y -= 8f;
                    if (y < BOTTOM_LIMIT) {
                        cs.close();
                        currentPage = new PDPage(PDRectangle.A4);
                        document.addPage(currentPage);
                        pages.add(currentPage);
                        cs = new PDPageContentStream(document, currentPage);
                        y = drawContinuationHeader(cs, fonts, safeTitleText, effectiveDate);
                    }
                    continue;
                }

                if (isDividerLine(line)) {
                    if (y - 12f < BOTTOM_LIMIT) {
                        cs.close();
                        currentPage = new PDPage(PDRectangle.A4);
                        document.addPage(currentPage);
                        pages.add(currentPage);
                        cs = new PDPageContentStream(document, currentPage);
                        y = drawContinuationHeader(cs, fonts, safeTitleText, effectiveDate);
                    }
                    cs.setStrokingColor(SLATE_300);
                    cs.setLineWidth(0.75f);
                    cs.moveTo(MARGIN_X, y);
                    cs.lineTo(PAGE_W - MARGIN_X, y);
                    cs.stroke();
                    y -= 12f;
                    continue;
                }

                boolean heading = isSectionHeading(line);
                if (heading) {
                    if (y - 34f < BOTTOM_LIMIT) {
                        cs.close();
                        currentPage = new PDPage(PDRectangle.A4);
                        document.addPage(currentPage);
                        pages.add(currentPage);
                        cs = new PDPageContentStream(document, currentPage);
                        y = drawContinuationHeader(cs, fonts, safeTitleText, effectiveDate);
                    }
                    y -= 4f;
                    float boxH = 22f;
                    cs.setNonStrokingColor(INDIGO_CALLOUT);
                    cs.addRect(MARGIN_X, y - boxH + 6f, CONTENT_W, boxH);
                    cs.fill();
                    cs.setStrokingColor(new Color(199, 210, 254));
                    cs.setLineWidth(0.75f);
                    cs.addRect(MARGIN_X, y - boxH + 6f, CONTENT_W, boxH);
                    cs.stroke();

                    drawTextLine(cs, fonts.bold, 10f, INDIGO_DARK, MARGIN_X + 8f, y - 9f, line, fonts.unicode, CONTENT_W - 16f);
                    y -= (boxH + 6f);
                    continue;
                }

                boolean indented = line.startsWith("  ");
                float textX = indented ? MARGIN_X + 14f : MARGIN_X + 2f;
                float maxW = PAGE_W - MARGIN_X - textX;
                List<String> wrapped = wrapTextForFont(line.trim(), fonts.regular, 9.5f, maxW, fonts.unicode);
                for (String wLine : wrapped) {
                    if (y - 16f < BOTTOM_LIMIT) {
                        cs.close();
                        currentPage = new PDPage(PDRectangle.A4);
                        document.addPage(currentPage);
                        pages.add(currentPage);
                        cs = new PDPageContentStream(document, currentPage);
                        y = drawContinuationHeader(cs, fonts, safeTitleText, effectiveDate);
                    }
                    drawTextLine(cs, fonts.regular, 9.5f, SLATE_900, textX, y, wLine, fonts.unicode, maxW);
                    y -= 14.5f;
                }
            }

            cs.close();

            // Stamp page numbers on every page
            int totalPages = pages.size();
            for (int p = 0; p < totalPages; p++) {
                try (PDPageContentStream footerCs = new PDPageContentStream(
                        document, pages.get(p), PDPageContentStream.AppendMode.APPEND, true, true)) {
                    footerCs.setStrokingColor(SLATE_300);
                    footerCs.setLineWidth(0.75f);
                    footerCs.moveTo(MARGIN_X, 44f);
                    footerCs.lineTo(PAGE_W - MARGIN_X, 44f);
                    footerCs.stroke();

                    drawTextLine(
                            footerCs,
                            fonts.regular,
                            8f,
                            SLATE_500,
                            MARGIN_X,
                            30f,
                            "Generisano kroz DriveDesk sistem - dokumentacija autoškole BiH",
                            fonts.unicode,
                            360f
                    );

                    String pageLabel = "Stranica " + (p + 1) + "/" + totalPages;
                    String preparedPageLabel = sanitizeForFont(pageLabel, fonts.unicode);
                    float labelWidth = fonts.bold.getStringWidth(preparedPageLabel) / 1000f * 8.5f;
                    drawTextLine(
                            footerCs,
                            fonts.bold,
                            8.5f,
                            SLATE_700,
                            PAGE_W - MARGIN_X - labelWidth,
                            30f,
                            pageLabel,
                            fonts.unicode,
                            120f
                    );
                }
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Greška prilikom generisanja PDF dokumenta putem PDFBox biblioteke.", ex);
        }
    }

    /**
     * Renderuje prvu stranicu PDF dokumenta kao PNG sliku za ugrađeni JavaFX pregled.
     */
    public static byte[] renderFirstPagePng(byte[] pdfBytes) throws IOException {
        if (pdfBytes == null || pdfBytes.length == 0) {
            return new byte[0];
        }
        try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
            if (doc.getNumberOfPages() <= 0) {
                return new byte[0];
            }
            PDFRenderer renderer = new PDFRenderer(doc);
            BufferedImage image = renderer.renderImageWithDPI(0, 144f);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "png", baos);
            return baos.toByteArray();
        }
    }

    /**
     * Ekstraktuje tekst iz PDF bajtova koristeći PDFBox PDFTextStripper.
     */
    public static String extractText(byte[] pdfBytes) throws IOException {
        if (pdfBytes == null || pdfBytes.length == 0) {
            return "";
        }
        try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
            return new PDFTextStripper().getText(doc);
        }
    }

    private static float drawFirstPageHeader(PDPageContentStream cs,
                                             FontBundle fonts,
                                             String title,
                                             String subtitle,
                                             LocalDate effectiveDate) throws IOException {
        float bannerH = 88f;
        float bannerY = PAGE_H - 36f - bannerH;

        cs.setNonStrokingColor(INDIGO_DARK);
        cs.addRect(MARGIN_X, bannerY, CONTENT_W, bannerH);
        cs.fill();

        cs.setNonStrokingColor(INDIGO_ACCENT);
        cs.addRect(MARGIN_X, bannerY + bannerH - 5f, CONTENT_W, 5f);
        cs.fill();

        drawTextLine(
                cs,
                fonts.bold,
                8f,
                INDIGO_MUTED,
                MARGIN_X + 16f,
                bannerY + bannerH - 20f,
                "DRIVEDESK AUTOŠKOLA · BOSNA I HERCEGOVINA",
                fonts.unicode,
                CONTENT_W - 140f
        );

        String dateStr = "Datum: " + effectiveDate.format(DATE_FMT);
        String prepDate = sanitizeForFont(dateStr, fonts.unicode);
        float dateW = fonts.regular.getStringWidth(prepDate) / 1000f * 8.5f;
        drawTextLine(
                cs,
                fonts.regular,
                8.5f,
                INDIGO_SOFT_TEXT,
                PAGE_W - MARGIN_X - 16f - dateW,
                bannerY + bannerH - 20f,
                dateStr,
                fonts.unicode,
                130f
        );

        List<String> titleLines = wrapTextForFont(title, fonts.bold, 12.5f, CONTENT_W - 32f, fonts.unicode);
        float titleY = bannerY + bannerH - 40f;
        for (int i = 0; i < Math.min(2, titleLines.size()); i++) {
            drawTextLine(cs, fonts.bold, 12.5f, Color.WHITE, MARGIN_X + 16f, titleY, titleLines.get(i), fonts.unicode, CONTENT_W - 32f);
            titleY -= 15f;
        }

        drawTextLine(
                cs,
                fonts.regular,
                8.5f,
                INDIGO_SOFT_TEXT,
                MARGIN_X + 16f,
                bannerY + 12f,
                subtitle,
                fonts.unicode,
                CONTENT_W - 32f
        );

        // Subtle metadata strip under header
        float metaY = bannerY - 26f;
        cs.setNonStrokingColor(SURFACE_ALT);
        cs.addRect(MARGIN_X, metaY, CONTENT_W, 20f);
        cs.fill();
        cs.setStrokingColor(SLATE_200);
        cs.setLineWidth(0.75f);
        cs.addRect(MARGIN_X, metaY, CONTENT_W, 20f);
        cs.stroke();

        drawTextLine(
                cs,
                fonts.regular,
                8f,
                SLATE_700,
                MARGIN_X + 10f,
                metaY + 6.5f,
                "Službeni dokument sistema DriveDesk   |   Format: A4 PDF   |   Datum objave: " + effectiveDate.format(DATE_FMT),
                fonts.unicode,
                CONTENT_W - 20f
        );

        return metaY - 20f;
    }

    private static float drawContinuationHeader(PDPageContentStream cs,
                                                FontBundle fonts,
                                                String title,
                                                LocalDate effectiveDate) throws IOException {
        float headerY = PAGE_H - 42f;
        drawTextLine(
                cs,
                fonts.bold,
                9f,
                SLATE_700,
                MARGIN_X,
                headerY,
                title + " - nastavak",
                fonts.unicode,
                CONTENT_W - 120f
        );
        String dateStr = "Datum: " + effectiveDate.format(DATE_FMT);
        String prepDate = sanitizeForFont(dateStr, fonts.unicode);
        float dateW = fonts.regular.getStringWidth(prepDate) / 1000f * 8.5f;
        drawTextLine(cs, fonts.regular, 8.5f, SLATE_500, PAGE_W - MARGIN_X - dateW, headerY, dateStr, fonts.unicode, 120f);

        cs.setStrokingColor(SLATE_300);
        cs.setLineWidth(0.75f);
        cs.moveTo(MARGIN_X, headerY - 8f);
        cs.lineTo(PAGE_W - MARGIN_X, headerY - 8f);
        cs.stroke();

        return headerY - 26f;
    }

    private static float drawTableHeaderRow(PDPageContentStream cs,
                                            FontBundle fonts,
                                            String[] headers,
                                            float[] colWidths,
                                            float y) throws IOException {
        float rowH = 22f;
        float topY = y + 4f;
        cs.setNonStrokingColor(INDIGO_DARK);
        cs.addRect(MARGIN_X, topY - rowH, CONTENT_W, rowH);
        cs.fill();

        float x = MARGIN_X;
        for (int i = 0; i < headers.length && i < colWidths.length; i++) {
            drawTextLine(cs, fonts.bold, 8.5f, Color.WHITE, x + 6f, topY - 14.5f, headers[i], fonts.unicode, colWidths[i] - 12f);
            x += colWidths[i];
        }
        return topY - rowH - 2f;
    }

    private static float drawTableDataRow(PDPageContentStream cs,
                                          FontBundle fonts,
                                          String[] cells,
                                          float[] colWidths,
                                          float y,
                                          boolean shaded) throws IOException {
        float rowH = 18f;
        cs.setNonStrokingColor(shaded ? SURFACE_ALT : Color.WHITE);
        cs.addRect(MARGIN_X, y - rowH + 4f, CONTENT_W, rowH);
        cs.fill();

        cs.setStrokingColor(SLATE_200);
        cs.setLineWidth(0.6f);
        cs.moveTo(MARGIN_X, y - rowH + 4f);
        cs.lineTo(PAGE_W - MARGIN_X, y - rowH + 4f);
        cs.stroke();

        float x = MARGIN_X;
        for (int i = 0; i < colWidths.length; i++) {
            String cell = i < cells.length ? cells[i] : "";
            drawTextLine(cs, fonts.regular, 8.5f, SLATE_900, x + 6f, y - 9f, cell, fonts.unicode, colWidths[i] - 12f);
            x += colWidths[i];
        }
        return y - rowH;
    }

    private static float[] computeTableColWidths(String[] headers, List<String[]> rows) {
        int cols = Math.max(1, headers.length);
        float[] weights = new float[cols];
        float sum = 0f;
        for (int c = 0; c < cols; c++) {
            int maxLen = Math.max(4, headers[c].length());
            for (String[] row : rows) {
                if (c < row.length) {
                    maxLen = Math.max(maxLen, row[c].length());
                }
            }
            weights[c] = Math.min(38f, Math.max(6f, maxLen));
            sum += weights[c];
        }
        float[] widths = new float[cols];
        for (int c = 0; c < cols; c++) {
            widths[c] = (weights[c] / sum) * CONTENT_W;
        }
        return widths;
    }

    private static boolean isTableRow(String line) {
        return line != null && line.contains("|") && !line.trim().startsWith("---");
    }

    private static String[] splitTableCells(String line) {
        String[] parts = line.split("\\|");
        for (int i = 0; i < parts.length; i++) {
            parts[i] = parts[i].trim();
        }
        return parts;
    }

    private static boolean isDividerLine(String line) {
        String trimmed = line.trim();
        return trimmed.length() >= 8 && (trimmed.matches("[-=_]+"));
    }

    private static boolean isSectionHeading(String line) {
        String t = line.trim();
        return t.startsWith("ČLAN ")
                || t.startsWith("CLAN ")
                || t.startsWith("POGLAVLJE ")
                || t.matches("^[1-9]\\.\\s+[A-ZČĆŽŠĐ].*");
    }

    private static void drawTextLine(PDPageContentStream cs,
                                     PDFont font,
                                     float fontSize,
                                     Color color,
                                     float x,
                                     float y,
                                     String text,
                                     boolean unicode,
                                     float maxWidth) throws IOException {
        String fitted = fitText(text, font, fontSize, maxWidth, unicode);
        cs.beginText();
        cs.setNonStrokingColor(color);
        cs.setFont(font, fontSize);
        cs.newLineAtOffset(x, y);
        cs.showText(fitted);
        cs.endText();
    }

    private static String fitText(String rawText, PDFont font, float fontSize, float maxWidth, boolean unicode)
            throws IOException {
        String s = filterEncodable(sanitizeForFont(rawText, unicode), font);
        if (s.isEmpty() || maxWidth <= 8f) {
            return s;
        }
        if (font.getStringWidth(s) / 1000f * fontSize <= maxWidth) {
            return s;
        }
        String trimmed = s;
        while (trimmed.length() > 1 && font.getStringWidth(trimmed + "...") / 1000f * fontSize > maxWidth) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed.length() < s.length() ? trimmed + "..." : s;
    }

    private static List<String> wrapTextForFont(String rawText,
                                                PDFont font,
                                                float fontSize,
                                                float maxWidth,
                                                boolean unicode) throws IOException {
        String sanitized = filterEncodable(sanitizeForFont(rawText, unicode), font);
        List<String> lines = new ArrayList<>();
        if (sanitized.isEmpty()) {
            lines.add("");
            return lines;
        }
        String[] words = sanitized.split("\\s+");
        StringBuilder current = new StringBuilder();
        for (String word : words) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (font.getStringWidth(candidate) / 1000f * fontSize <= maxWidth) {
                current.setLength(0);
                current.append(candidate);
            } else {
                if (!current.isEmpty()) {
                    lines.add(current.toString());
                }
                current.setLength(0);
                current.append(word);
            }
        }
        if (!current.isEmpty()) {
            lines.add(current.toString());
        }
        return lines;
    }

    private static String filterEncodable(String text, PDFont font) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        try {
            font.encode(text);
            return text;
        } catch (Exception ignored) {
            StringBuilder safe = new StringBuilder(text.length());
            for (int i = 0; i < text.length(); i++) {
                String ch = String.valueOf(text.charAt(i));
                try {
                    font.encode(ch);
                    safe.append(ch);
                } catch (Exception e) {
                    safe.append(' ');
                }
            }
            return safe.toString();
        }
    }

    private static String sanitizeForFont(String input, boolean unicode) {
        if (input == null) {
            return "";
        }
        String normalized = input
                .replace('\t', ' ')
                .replace('\r', ' ')
                .replace('\n', ' ')
                .replace('\u00A0', ' ')
                .replace('–', '-')
                .replace('—', '-')
                .replace("„", "\"")
                .replace("“", "\"")
                .replace("”", "\"");
        return unicode ? normalized : toAscii(normalized);
    }

    private static FontBundle resolveFonts(PDDocument document) {
        PDFont regular = loadFirstAvailableTtf(document, REGULAR_FONT_CANDIDATES);
        PDFont bold = loadFirstAvailableTtf(document, BOLD_FONT_CANDIDATES);
        if (regular != null && bold != null) {
            return new FontBundle(regular, bold, true);
        }
        if (regular != null) {
            return new FontBundle(regular, regular, true);
        }
        return new FontBundle(
                new PDType1Font(Standard14Fonts.FontName.HELVETICA),
                new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD),
                false
        );
    }

    private static PDFont loadFirstAvailableTtf(PDDocument document, String[] paths) {
        for (String p : paths) {
            File f = new File(p);
            if (f.isFile() && f.canRead()) {
                try {
                    return PDType0Font.load(document, f);
                } catch (IOException ignored) {
                }
            }
        }
        return null;
    }

    private record FontBundle(PDFont regular, PDFont bold, boolean unicode) {
    }

    public static String toAscii(String input) {
        if (input == null) {
            return "";
        }
        return input
                .replace("č", "c").replace("Č", "C")
                .replace("ć", "c").replace("Ć", "C")
                .replace("š", "s").replace("Š", "S")
                .replace("ž", "z").replace("Ž", "Z")
                .replace("đ", "dj").replace("Đ", "Dj")
                .replaceAll("[^\\x20-\\x7E]", " ");
    }
}
