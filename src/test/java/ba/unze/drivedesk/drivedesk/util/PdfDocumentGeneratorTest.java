package ba.unze.drivedesk.drivedesk.util;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PdfDocumentGeneratorTest {

    @Test
    void generatesValidReadableBiHPdfsWithPdfBox() throws IOException {
        LocalDate date = LocalDate.of(2026, 5, 14);

        byte[] rulebook = PdfDocumentGenerator.buildRulebookBiH(date);
        byte[] zoobs = PdfDocumentGenerator.buildZoobsExtractBiH(date);
        byte[] form = PdfDocumentGenerator.buildExamApplicationForm(date);
        byte[] log = PdfDocumentGenerator.buildTrainingLogPdf(date);
        byte[] generic = PdfDocumentGenerator.buildGenericDocumentPdf("Test Naslov", "Podnaslov", "Kratak opis", date);

        assertValidPdf(rulebook, "PRAVILNIK O NACINU I USLOVIMA", "14.05.2026.");
        assertValidPdf(zoobs, "ZAKON O OSNOVAMA SIGURNOSTI SAOBRACAJA", "KAZNENI BODOVI");
        assertValidPdf(form, "PRIJAVA ZA POLAGANJE VOZACKOG ISPITA", "JMBG");
        assertValidPdf(log, "EVIDENCIONI KARTON PRAKTICNE OBUKE", "Stranica 2/2");
        assertValidPdf(generic, "Test Naslov", "Kratak opis");

        byte[] previewPng = PdfDocumentGenerator.renderFirstPagePng(rulebook);
        assertNotNull(previewPng);
        assertTrue(previewPng.length > 100);
        assertEquals((byte) 0x89, previewPng[0]);
        assertEquals((byte) 0x50, previewPng[1]); // 'P'
        assertEquals((byte) 0x4E, previewPng[2]); // 'N'
        assertEquals((byte) 0x47, previewPng[3]); // 'G'
    }

    private void assertValidPdf(byte[] pdfBytes, String expectedHeader, String expectedContent) throws IOException {
        assertNotNull(pdfBytes);
        assertTrue(pdfBytes.length > 400);

        String ascii = new String(pdfBytes, StandardCharsets.US_ASCII);
        assertTrue(ascii.startsWith("%PDF-"));
        assertTrue(ascii.trim().endsWith("%%EOF"));

        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            assertTrue(document.getNumberOfPages() >= 1);
            String extracted = new PDFTextStripper().getText(document);
            String normalizedExtracted = PdfDocumentGenerator.toAscii(extracted).toLowerCase();
            assertTrue(
                    normalizedExtracted.contains(PdfDocumentGenerator.toAscii(expectedHeader).toLowerCase()),
                    "Očekivano zaglavlje nije pronađeno u PDF-u: " + expectedHeader
            );
            assertTrue(
                    normalizedExtracted.contains(PdfDocumentGenerator.toAscii(expectedContent).toLowerCase()),
                    "Očekivani sadržaj nije pronađen u PDF-u: " + expectedContent
            );
        }
    }
}
