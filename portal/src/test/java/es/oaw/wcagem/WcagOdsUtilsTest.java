package es.oaw.wcagem;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.odftoolkit.odfdom.doc.OdfSpreadsheetDocument;
import org.odftoolkit.odfdom.doc.table.OdfTable;

class WcagOdsUtilsTest {
    @TempDir
    File tmpDir;

    @Test
    void generateOds_writesDateAndTechAndSampleRow() throws Exception {
        // 1) Create a minimal template ODS with required sheets
        File template = new File(tmpDir, "template.ods");
        createMinimalTemplate(template);

        // 2) Build minimal report with 1 webpage and 0 nowebpage and empty audit results
        WcagEmReport report = TestReportFactory.minimalReport(
                Collections.singletonList(TestReportFactory.webpage("Home", "https://example.org")),
                Collections.emptyList(),
                Collections.emptyList()
        );

        // 3) Generate
        OdfSpreadsheetDocument doc = WcagOdsUtils.generateOds(template, report, false);

        // 4) Assert cells (spot checks)
        OdfTable ambit = doc.getTableByName("01.Definición de ámbito");
        assertNotNull(ambit);
        assertFalse(getCellString(ambit, 2, 34).isEmpty(), "C35 must have a date");

        OdfTable tech = doc.getTableByName("02.Tecnologías");
        assertEquals("Sí", getCellString(tech, 2, 8), "C9");
        assertEquals("Sí", getCellString(tech, 2, 11), "C12");
        assertEquals("Sí", getCellString(tech, 2, 12), "C13");

        OdfTable sample = doc.getTableByName("03.Muestra");
        // initRow=8 => row index 7. Column C=2, D=3, F=5
        assertEquals("Home", getCellString(sample, 2, 7));
        assertEquals("Página Web", getCellString(sample, 3, 7));
        assertEquals("https://example.org", getCellString(sample, 5, 7));
    }

    @Test
    void generateOds_respectsMaxPages() throws Exception {
        File template = new File(tmpDir, "template2.ods");
        createMinimalTemplate(template);

        // 40 webpages -> should only write 35
        java.util.List<Webpage> pages = new java.util.ArrayList<>();
        for (int i = 0; i < 40; i++) {
            pages.add(TestReportFactory.webpage("T" + i, "https://example.org/" + i));
        }

        WcagEmReport report = TestReportFactory.minimalReport(pages, Collections.emptyList(), Collections.emptyList());

        OdfSpreadsheetDocument doc = WcagOdsUtils.generateOds(template, report, false);
        OdfTable sample = doc.getTableByName("03.Muestra");

        // last written row is initRow 8 + 34 = 42 (1-based), index 41 (0-based)
        assertEquals("T34", getCellString(sample, 2, 7 + 34));
        // row after last should remain empty
        assertEquals("", getCellString(sample, 2, 7 + 35));
    }

    private static void createMinimalTemplate(File target) throws Exception {
        OdfSpreadsheetDocument doc = OdfSpreadsheetDocument.newSpreadsheetDocument();

        // Remove default sheet names ambiguity: add required tables explicitly
        // Some ODFDOM versions create "Sheet1" by default; we keep it but add ours.
        for (String name : Arrays.asList(
                "01.Definición de ámbito",
                "02.Tecnologías",
                "03.Muestra",
                "R5.Genéricos",
                "R6.Voz",
                "R9.Web",
                "R10.Documentos no web",
                "R11.Software",
                "R12.ServiciosApoyo"
        )) {
            OdfTable t = OdfTable.newTable(doc, 2500, 10); // enough rows for your max indexes
            t.setTableName(name);
            doc.getTableList().add(t);
        }

        doc.save(target);
        assertTrue(Files.size(target.toPath()) > 0, "Template should be saved");
    }

    private static String getCellString(OdfTable t, int col, int row) {
        // col, row are 0-based
        String v = t.getCellByPosition(col, row).getStringValue();
        return v == null ? "" : v;
    }
}
