package ba.unze.drivedesk.drivedesk.util;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Locale;
import static org.junit.jupiter.api.Assertions.*;

/** Checks the six actual templates retained by DocumentService and their readability. */
class PdfDocumentGeneratorTest {
    private static final LocalDate DATE = LocalDate.of(2026, 5, 14);

    @Test
    void generatesValidReadableBiHPdfsWithPdfBox() throws IOException {
        assertValidPdf(PdfDocumentGenerator.buildExamRulesReferenceBiH(DATE),
                "PRAVILNIK O ORGANIZACIJI ISPITA", "PRAKTICNI ISPIT");
        assertValidPdf(PdfDocumentGenerator.buildZoobsBiHReference(DATE),
                "ZOOBS BiH", "DOKAZI I TESTOVI");
        assertValidPdf(PdfDocumentGenerator.buildExamApplicationBiHTemplate(DATE),
                "PRIJAVA ZA POLAGANJE VOZACKOG ISPITA", "Ime i prezime");
        byte[] log = PdfDocumentGenerator.buildTrainingLogBiHTemplate(DATE);
        assertValidPdf(log, "EVIDENCIONI KARTON PRAKTICNE OBUKE", "Stranica 2/2");
        try (PDDocument document = Loader.loadPDF(log)) {
            assertEquals(2, document.getNumberOfPages());
        }
        assertValidPdf(PdfDocumentGenerator.buildTrainingAgreementTemplate(DATE),
                "UGOVOR O OSPOSOBLJAVANJU KANDIDATA", "JMBG");
        assertValidPdf(PdfDocumentGenerator.buildTrainingCompletionCertificateTemplate(DATE),
                "POTVRDA O ZAVRSENOJ OBUCI", "Broj evidentiranih casova");
        assertValidPdf(PdfDocumentGenerator.buildGenericDocumentPdf("Test Naslov", "Podnaslov", "Kratak opis", DATE),
                "Test Naslov", "Kratak opis");
    }

    @Test
    void generatedPdfCanBeRenderedForPreview() throws IOException {
        // The saved PDF must be renderable even though the original documentation
        // UI opens PDFs externally rather than rendering an in-app thumbnail.
        byte[] bytes = PdfDocumentGenerator.buildExamRulesReferenceBiH(DATE);
        try (PDDocument document = Loader.loadPDF(bytes)) {
            var preview = new PDFRenderer(document).renderImageWithDPI(0, 72);
            assertNotNull(preview);
            assertTrue(preview.getWidth() > 100);
            assertTrue(preview.getHeight() > 100);
        }
    }

    private void assertValidPdf(byte[] bytes, String header, String content) throws IOException {
        assertNotNull(bytes);
        assertTrue(bytes.length > 400);
        String ascii = new String(bytes, StandardCharsets.US_ASCII);
        assertTrue(ascii.startsWith("%PDF-"));
        assertTrue(ascii.trim().endsWith("%%EOF"));
        try (PDDocument document = Loader.loadPDF(bytes)) {
            assertTrue(document.getNumberOfPages() >= 1);
            String text = normalize(new PDFTextStripper().getText(document));
            assertTrue(text.contains(normalize(header)), "Nedostaje naslov: " + header);
            assertTrue(text.contains(normalize(content)), "Nedostaje sadržaj: " + content);
            assertTrue(text.contains("14.05.2026."), "Nedostaje datum izdavanja.");
        }
    }

    private static String normalize(String text) {
        return PdfDocumentGenerator.toAscii(text)
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }
}
