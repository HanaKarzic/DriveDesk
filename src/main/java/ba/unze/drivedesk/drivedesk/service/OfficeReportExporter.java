package ba.unze.drivedesk.drivedesk.service;

import ba.unze.drivedesk.drivedesk.service.ReportsService.KpiMetric;
import ba.unze.drivedesk.drivedesk.service.ReportsService.ReportSnapshot;
import ba.unze.drivedesk.drivedesk.service.ReportsService.ReportTableRow;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Writes small, standards-compliant Office Open XML workbooks and documents without a runtime dependency. */
final class OfficeReportExporter {
    private OfficeReportExporter() { }

    static void writeXlsx(ReportSnapshot report, String author, Path target) throws IOException {
        List<List<String>> rows = reportRows(report, author);
        try (ZipOutputStream zip = open(target)) {
            entry(zip, "[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/><Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/><Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/></Types>");
            entry(zip, "_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");
            entry(zip, "xl/workbook.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets><sheet name=\"Izvještaj\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>");
            entry(zip, "xl/_rels/workbook.xml.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/><Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/></Relationships>");
            entry(zip, "xl/styles.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><fonts count=\"2\"><font><sz val=\"10\"/><name val=\"Aptos\"/></font><font><b/><color rgb=\"FFFFFFFF\"/><sz val=\"10\"/><name val=\"Aptos\"/></font></fonts><fills count=\"3\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill><fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF312E81\"/><bgColor indexed=\"64\"/></patternFill></fill></fills><borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders><cellStyleXfs count=\"1\"><xf/></cellStyleXfs><cellXfs count=\"3\"><xf fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/><xf fontId=\"1\" fillId=\"2\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\"/><xf fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/></cellXfs></styleSheet>");
            StringBuilder sheet = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?><worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><cols><col min=\"1\" max=\"1\" width=\"30\" customWidth=\"1\"/><col min=\"2\" max=\"6\" width=\"22\" customWidth=\"1\"/></cols><sheetData>");
            for (int r = 0; r < rows.size(); r++) {
                sheet.append("<row r=\"").append(r + 1).append("\">");
                List<String> values = rows.get(r);
                for (int c = 0; c < values.size(); c++) {
                    String ref = columnName(c + 1) + (r + 1);
                    int style = r == 0 || r == 2 || r == 3 + report.kpis().size() ? 1 : r == rows.size() - 1 ? 2 : 0;
                    sheet.append("<c r=\"").append(ref).append("\" t=\"inlineStr\" s=\"").append(style).append("\"><is><t xml:space=\"preserve\">")
                            .append(xml(values.get(c))).append("</t></is></c>");
                }
                sheet.append("</row>");
            }
            sheet.append("</sheetData></worksheet>");
            entry(zip, "xl/worksheets/sheet1.xml", sheet.toString());
        }
    }

    static void writeDocx(ReportSnapshot report, String author, Path target) throws IOException {
        List<List<String>> rows = reportRows(report, author);
        StringBuilder body = new StringBuilder();
        body.append(paragraph("DriveDesk", "Title"));
        body.append(paragraph(report.title(), "Heading1"));
        body.append(paragraph(report.subtitle(), "Normal"));
        body.append(paragraph("Datum: " + LocalDate.now() + "   |   Period: " + report.periodLabel() + "   |   Opseg: " + report.scopeLabel() + "   |   Izradio: " + safe(author), "Normal"));
        body.append(paragraph("Ključni pokazatelji", "Heading2"));
        for (KpiMetric metric : report.kpis()) body.append(paragraph(metric.label() + ": " + metric.value() + (metric.note() == null ? "" : " — " + metric.note()), "Normal"));
        body.append(paragraph("Detaljan pregled", "Heading2"));
        body.append(table(rows, 3 + report.kpis().size()));
        body.append(paragraph(report.summaryFooter(), "Normal"));
        String document = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>" + body + "<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"900\" w:right=\"900\" w:bottom=\"900\" w:left=\"900\"/></w:sectPr></w:body></w:document>";
        try (ZipOutputStream zip = open(target)) {
            entry(zip, "[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/><Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/></Types>");
            entry(zip, "_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/></Relationships>");
            entry(zip, "word/document.xml", document);
            entry(zip, "word/styles.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><w:styles xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/><w:rPr><w:rFonts w:ascii=\"Aptos\" w:hAnsi=\"Aptos\"/><w:sz w:val=\"20\"/></w:rPr></w:style><w:style w:type=\"paragraph\" w:styleId=\"Title\"><w:name w:val=\"Title\"/><w:rPr><w:b/><w:color w:val=\"312E81\"/><w:sz w:val=\"36\"/></w:rPr></w:style><w:style w:type=\"paragraph\" w:styleId=\"Heading1\"><w:name w:val=\"heading 1\"/><w:rPr><w:b/><w:color w:val=\"312E81\"/><w:sz w:val=\"28\"/></w:rPr></w:style><w:style w:type=\"paragraph\" w:styleId=\"Heading2\"><w:name w:val=\"heading 2\"/><w:rPr><w:b/><w:color w:val=\"4338CA\"/><w:sz w:val=\"24\"/></w:rPr></w:style></w:styles>");
        }
    }

    private static List<List<String>> reportRows(ReportSnapshot report, String author) {
        List<List<String>> rows = new ArrayList<>();
        rows.add(List.of(report.title(), "", "", "", "", ""));
        rows.add(List.of("Period: " + report.periodLabel(), "Opseg: " + report.scopeLabel(), "Datum: " + LocalDate.now(), "Izradio: " + safe(author), "", ""));
        rows.add(List.of("Ključni pokazatelji", "Vrijednost", "Napomena", "", "", ""));
        for (KpiMetric metric : report.kpis()) rows.add(List.of(metric.label(), metric.value(), safe(metric.note()), "", "", ""));
        rows.add(report.headers());
        for (ReportTableRow row : report.rows()) rows.add(List.of(row.col1(), row.col2(), row.col3(), row.col4(), row.col5(), row.col6()));
        rows.add(List.of(report.summaryFooter(), "", "", "", "", ""));
        return rows;
    }

    private static String table(List<List<String>> rows, int reportHeaderRow) {
        StringBuilder xml = new StringBuilder("<w:tbl><w:tblPr><w:tblBorders><w:top w:val=\"single\" w:sz=\"4\" w:color=\"CBD5E1\"/><w:left w:val=\"single\" w:sz=\"4\" w:color=\"CBD5E1\"/><w:bottom w:val=\"single\" w:sz=\"4\" w:color=\"CBD5E1\"/><w:right w:val=\"single\" w:sz=\"4\" w:color=\"CBD5E1\"/><w:insideH w:val=\"single\" w:sz=\"4\" w:color=\"CBD5E1\"/><w:insideV w:val=\"single\" w:sz=\"4\" w:color=\"CBD5E1\"/></w:tblBorders></w:tblPr>");
        for (int r = 0; r < rows.size(); r++) {
            xml.append("<w:tr>");
            for (String value : rows.get(r)) {
                xml.append("<w:tc><w:tcPr><w:tcW w:w=\"1800\" w:type=\"dxa\"/>");
                if (r == 0 || r == reportHeaderRow) xml.append("<w:shd w:fill=\"312E81\"/>");
                xml.append("</w:tcPr><w:p><w:r>");
                if (r == 0 || r == reportHeaderRow) xml.append("<w:rPr><w:color w:val=\"FFFFFF\"/><w:b/></w:rPr>");
                xml.append("<w:t xml:space=\"preserve\">").append(xml(value)).append("</w:t></w:r></w:p></w:tc>");
            }
            xml.append("</w:tr>");
        }
        return xml.append("</w:tbl>").toString();
    }

    private static String paragraph(String text, String style) {
        return "<w:p><w:pPr><w:pStyle w:val=\"" + style + "\"/></w:pPr><w:r><w:t xml:space=\"preserve\">" + xml(text) + "</w:t></w:r></w:p>";
    }

    private static ZipOutputStream open(Path target) throws IOException {
        if (target.getParent() != null) Files.createDirectories(target.getParent());
        return new ZipOutputStream(Files.newOutputStream(target));
    }

    private static void entry(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String columnName(int index) {
        StringBuilder result = new StringBuilder();
        while (index > 0) { int rem = (index - 1) % 26; result.insert(0, (char) ('A' + rem)); index = (index - 1) / 26; }
        return result.toString();
    }

    private static String safe(String value) { return value == null ? "" : value; }

    private static String xml(String value) {
        return safe(value).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;");
    }
}
