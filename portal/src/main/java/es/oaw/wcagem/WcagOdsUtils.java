package es.oaw.wcagem;

import java.io.File;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.apache.commons.io.FileUtils;
import org.odftoolkit.odfdom.doc.OdfSpreadsheetDocument;
import org.odftoolkit.odfdom.doc.table.OdfTable;
import org.odftoolkit.odfdom.doc.table.OdfTableCell;

import es.inteco.plugin.dao.DataBaseManager;
import es.inteco.rastreador2.actionform.semillas.PlantillaForm;
import es.inteco.rastreador2.dao.plantilla.PlantillaDAO;

/**
 * The Class WcagOdsUtils.
 * 
 * Generates an ods
 * 
 */
public final class WcagOdsUtils {
	/** The Constant MAX_PAGES. */
	private static final int MAX_PAGES = 35;
	/** The Constant EARL_INAPPLICABLE. */
	private static final String EARL_INAPPLICABLE = "earl:inapplicable";
	/** The Constant EARL_FAILED. */
	private static final String EARL_FAILED = "earl:failed";
	/** The Constant EARL_PASSED. */
	private static final String EARL_PASSED = "earl:passed";
	/** The Constant EARL_CANNOT_TELL. */
	private static final String EARL_CANNOT_TELL = "earl:cantTell";
	/** Default value N/A */
	//private static final String DEFAULT_VALUE_NA = "N/A";
	/** Default value N/T */
	private static final String DEFAULT_VALUE_NT = "N/T";

	/**
	 * Gets the ods template.
	 *
	 * @return the ods template
	 * @throws Exception the exception
	 */
	private static File getOdsTemplate() throws Exception {
		PlantillaForm plantilla = PlantillaDAO.findByType(DataBaseManager.getConnection(), "ods");
		if (plantilla != null && plantilla.getDocumento() != null && plantilla.getDocumento().length > 0) {
			File f = File.createTempFile("tmp_template", ".ods");
			FileUtils.writeByteArrayToFile(f, plantilla.getDocumento());
			return f;
		}
		return null;
	}

	/**
	 * Generate ods.
	 *
	 * @param report the report
	 * @return the spread sheet
	 * @throws Exception the exception
	 */
	public static OdfSpreadsheetDocument generateOds(final WcagEmReport report, boolean pdfActive) throws Exception {
		// Get file from database
		File inputFile = getOdsTemplate();
		if (inputFile == null) {
            throw new IllegalStateException("ODS template not found in database (Plantilla type 'ods').");
        }
		return generateOds(inputFile, report, pdfActive);	
	}

	public static OdfSpreadsheetDocument generateOds(final File templateOds,
    		final WcagEmReport report,
            final boolean pdfActive) throws Exception {
		if (templateOds == null || !templateOds.exists() || !templateOds.isFile()) {
			throw new IllegalArgumentException("Template ODS file is missing or invalid: " + templateOds);
		}

		// ODFDOM 0.9.0: loadDocument returns OdfDocument (base), then cast
		final org.odftoolkit.odfdom.doc.OdfDocument odf =
				org.odftoolkit.odfdom.doc.OdfDocument.loadDocument(templateOds);

		if (!(odf instanceof OdfSpreadsheetDocument)) {
			throw new IllegalArgumentException("Template is not an ODS spreadsheet: " + templateOds);
		}

		final OdfSpreadsheetDocument workbook = (OdfSpreadsheetDocument) odf;

		// Fill cells (shared logic)
		fillWorkbook(workbook, report, pdfActive);

		return workbook;
	}

	private static void fillWorkbook(final OdfSpreadsheetDocument workbook,
    		final WcagEmReport report,
            final boolean pdfActive) throws Exception {
		// Date
		final OdfTable sheetAmbit = getSheet(workbook, "01.Definición de ámbito");
		DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyy");
		setCellString(sheetAmbit, "C35", fmt.format(OffsetDateTime.now(ZoneId.of("Europe/Madrid"))));
		// filt techs
		final OdfTable sheetTech = getSheet(workbook, "02.Tecnologías");
		setCellString(sheetTech, "C9", "Sí");
        setCellString(sheetTech, "C12", "Sí");
        setCellString(sheetTech, "C13", "Sí");
        final OdfTable sheetSample = getSheet(workbook, "03.Muestra");
		int resultsProcessed = 0;
		int initRow = 8; // Initial rowcount
		final List<Webpage> webpageList = report.getGraph().get(0).getStructuredSample().getWebpage();
		final List<NoWebpage> nowebpageList = report.getGraph().get(0).getStructuredSample().getNoWebpage();
		final int totalWebPages = webpageList != null ? webpageList.size() : 0;
		final int totalNonWebPages = nowebpageList != null ? nowebpageList.size() : 0;
		fillNotTell(workbook, totalWebPages < MAX_PAGES ? totalWebPages : MAX_PAGES, totalNonWebPages < MAX_PAGES ? totalNonWebPages : MAX_PAGES);
		if (webpageList != null) {
			for (Webpage webpage : webpageList) {
				if (resultsProcessed < MAX_PAGES) {
					resultsProcessed++;
					setCellString(sheetSample, "C" + initRow, webpage.getTitle());
					setCellString(sheetSample, "D" + initRow, "Página Web");
					setCellString(sheetSample, "E" + initRow, "");
					setCellString(sheetSample, "F" + initRow, webpage.getSource());
					initRow++;
				}
			}
		}
		if (nowebpageList != null) {
			for (NoWebpage nowebpage : nowebpageList) {
				if (resultsProcessed < MAX_PAGES) {
					resultsProcessed++;
					setCellString(sheetSample, "C" + initRow, nowebpage.getTitle());
                    setCellString(sheetSample, "D" + initRow, "Documento no web");
                    setCellString(sheetSample, "E" + initRow, "");
                    setCellString(sheetSample, "F" + initRow, nowebpage.getSource());
					initRow++;
				}
			}
		}
		final OdfTable sheetR9 = getSheet(workbook, "R9.Web");
		final OdfTable sheetR10 = getSheet(workbook, "R10.Documentos no web");
		
		resultsProcessed = 0;
		for (AuditResult auditResult : report.getGraph().get(0).getAuditResult()) {
			if (resultsProcessed < MAX_PAGES) {
				resultsProcessed++;
				switch (auditResult.getTest()) {
					// P1
					case "WCAG2:non-text-content":
						fillResult(sheetR9, auditResult, 19);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 19);
						break;
					case "WCAG2:info-and-relationships":
						fillResult(sheetR9, auditResult, 209);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 209);
						break;
					case "WCAG2:orientation":
						fillResult(sheetR9, auditResult, 323);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 323);
						break;
					case "WCAG2:identify-input-purpose":
						fillResult(sheetR9, auditResult, 361);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 361);
						break;
					case "WCAG2:contrast-minimum":
						fillResult(sheetR9, auditResult, 475);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 475);
						break;
					case "WCAG2:reflow":
						fillResult(sheetR9, auditResult, 589);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 589);
						break;
					case "WCAG2:text-spacing":
						fillResult(sheetR9, auditResult, 665);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 665);
						break;
					// P2
					case "WCAG2:keyboard":
						fillResult(sheetR9, auditResult, 741);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 741);
						break;
					case "WCAG2:timing-adjustable":
						fillResult(sheetR9, auditResult, 855);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 855);
						break;
					case "WCAG2:pause-stop-hide":
						fillResult(sheetR9, auditResult, 893);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 893);
						break;
					case "WCAG2:three-flashes-or-below-threshold":
						fillResult(sheetR9, auditResult, 931);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 931);
						break;
					case "WCAG2:bypass-blocks":
						fillResult(sheetR9, auditResult, 969);
						break;
					case "WCAG2:page-titled":
						fillResult(sheetR9, auditResult, 1007);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 969);
						break;
					case "WCAG2:focus-order":
						fillResult(sheetR9, auditResult, 1045);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 1007);
						break;
					case "WCAG2:link-purpose-in-context":
						fillResult(sheetR9, auditResult, 1083);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 1045);
						break;
					case "WCAG2:multiple-ways":
						fillResult(sheetR9, auditResult, 1121);
						break;
					case "WCAG2:focus-visible":
						fillResult(sheetR9, auditResult, 1197);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 1121);
						break;
					case "WCAG2:label-in-name":
						fillResult(sheetR9, auditResult, 1311);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 1235);
						break;
					// P3
					case "WCAG2:language-of-page":
						fillResult(sheetR9, auditResult, 1387);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 1311);
						break;
					case "WCAG2:language-of-parts":
						fillResult(sheetR9, auditResult, 1425);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 1349);
						break;
					case "WCAG2:on-focus":
						fillResult(sheetR9, auditResult, 1463);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 1387);
						break;
					case "WCAG2:on-input":
						fillResult(sheetR9, auditResult, 1501);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 1425);
						break;
					case "WCAG2:consistent-navigation":
						fillResult(sheetR9, auditResult, 1539);
						break;
					case "WCAG2:labels-or-instructions":
						fillResult(sheetR9, auditResult, 1653);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 1501);
						break;
					// p4
					case "WCAG2:parsing":
						fillResult(sheetR9, auditResult, 1767);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 1615);
						break;
					case "WCAG2:name-role-value":
						fillResult(sheetR9, auditResult, 1805);
						if(pdfActive) fillResultPdf(sheetR10, auditResult, 1653);
						break;
					default:
						break;
				}
			}
		}
		// R10 - Fill results
		setNoWebPages(sheetR10, totalNonWebPages, pdfActive);
		//FileUtils.doWithLock(f, transf)
	}

	private static void setNoWebPages(OdfTable sheetR10, int numElements, boolean pdfActive) {
		
		// N/T
		fillResultNoWeb(sheetR10, numElements, 57, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 95, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 133, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 171, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 247, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 285, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 323, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 361, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 399, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 437, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 475, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 513, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 551, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 589, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 627, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 665, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 703, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 741, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 779, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 817, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 855, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 893, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 931, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 1007, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 1045, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 1083, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 1121, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 1159, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 1197, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 1235, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 1273, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 1349, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 1387, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 1425, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 1463, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 1501, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 1539, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 1577, DEFAULT_VALUE_NT);
		fillResultNoWeb(sheetR10, numElements, 1691, DEFAULT_VALUE_NT);



		
	}

	/**
	 * Fill web results.
	 *
	 * @param sheet        the sheet
	 * @param auditResult  the audit result
	 * @param initRowValue the init row value
	 */
	private static void fillResult(final OdfTable sheet, AuditResult auditResult, final int initRowValue) {
		int initRow = initRowValue;
		int resultsProcessed = 0;
		for (HasPart hasPart : auditResult.getHasPart()) {
			if (resultsProcessed < MAX_PAGES) {
				String doc = (String) hasPart.getAdditionalProperties().get("Document");
				if (doc != null && !doc.contains("pdf")){
					clearCell(sheet, "D" + initRow);
					setCellString(sheet, "D" + initRow, odsOutcome(hasPart.getResult().getOutcome()));
					resultsProcessed++;
					initRow++;
				}
			}
		}
	}

	/**
	 * Extracted.
	 *
	 * @param sheet        the sheet
	 * @param auditResult  the audit result
	 * @param initRowValue the init row value
	 */
	private static void fillResultPdf(final OdfTable sheet, AuditResult auditResult, final int initRowValue) {
		int initRow = initRowValue;
		int resultsProcessed = 0;
		for (HasPart hasPart : auditResult.getHasPart()) {
			if (resultsProcessed < MAX_PAGES) {
				String doc = (String) hasPart.getAdditionalProperties().get("Document");
				if (doc != null && doc.contains("pdf")){
					clearCell(sheet, "D" + initRow);
					setCellString(sheet, "D" + initRow, odsOutcome(hasPart.getResult().getOutcome()));
					resultsProcessed++;
					initRow++;
				}
			}
		}
	}

	

	/**
	 * Fill no web results R10
	 * 
	 * @param sheet
	 * @param numNoWebPages
	 * @param initRowValue
	 */
	private static void fillResultNoWeb(final OdfTable sheet, int numNoWebPages, final int initRowValue, String defaultValue) {
		int initRow = initRowValue;
		int resultsProcessed = 0;
		for (int i = 0; i < numNoWebPages; i++) {
			if (resultsProcessed >= MAX_PAGES) break;
			clearCell(sheet, "D" + initRow);
            setCellString(sheet, "D" + initRow, defaultValue);
			resultsProcessed++;
			initRow++;
		}
	}

	/**
	 * Fill not tell.
	 *
	 * @param workbook   the workbook
	 * @param totalPages the total pages
	 */
	private static void fillNotTell(final OdfSpreadsheetDocument workbook, final int totalWebPages, final int totalNonWebPages) {
		final OdfTable sheetR5 = getSheet(workbook, "R5.Genéricos");
		int tableRowIndex = 19;
		while (tableRowIndex <= 129) {
			for (int i = 0; i < totalWebPages; i++) {
				setCellString(sheetR5, "D" + (i + tableRowIndex), DEFAULT_VALUE_NT);
			}
			tableRowIndex = tableRowIndex + 38;
		}
		final OdfTable sheetR6 = getSheet(workbook, "R6.Voz");
		tableRowIndex = 19;
		while (tableRowIndex <= 737) {
			for (int i = 0; i < totalWebPages; i++) {
				setCellString(sheetR6, "D" + (i + tableRowIndex), DEFAULT_VALUE_NT);
			}
			tableRowIndex = tableRowIndex + 38;
		}
		final OdfTable sheetR9 = getSheet(workbook, "R9.Web");
		tableRowIndex = 19;
		while (tableRowIndex <= 1915) {
			for (int i = 0; i < totalWebPages; i++) {
				setCellString(sheetR9, "D" + (i + tableRowIndex), DEFAULT_VALUE_NT);
			}
			tableRowIndex = tableRowIndex + 38;
		}
		
		final OdfTable sheetR10 = getSheet(workbook, "R10.Documentos no web");
		tableRowIndex = 19;
		while (tableRowIndex <= 1725) {
			for (int i = 0; i < totalNonWebPages; i++) {
				setCellString(sheetR10, "D" + (i + tableRowIndex), DEFAULT_VALUE_NT);
			}
			tableRowIndex = tableRowIndex + 38;
		}
		
		final OdfTable sheetR11 = getSheet(workbook, "R11.Software");
		tableRowIndex = 19;
		while (tableRowIndex <= 243) {
			for (int i = 0; i < totalWebPages; i++) {
				setCellString(sheetR11, "D" + (i + tableRowIndex), DEFAULT_VALUE_NT);
			}
			tableRowIndex = tableRowIndex + 38;
		}
		final OdfTable sheetR12 = getSheet(workbook, "R12.ServiciosApoyo");
		tableRowIndex = 19;
		while (tableRowIndex <= 205) {
			for (int i = 0; i < totalWebPages; i++) {
				setCellString(sheetR12, "D" + (i + tableRowIndex), DEFAULT_VALUE_NT);
			}
			tableRowIndex = tableRowIndex + 38;
		}
	}

	/**
	 * Ods outcome.
	 *
	 * @param jsonOutcome the json outcome
	 * @return the string
	 */
	private static String odsOutcome(final String jsonOutcome) {
		switch (jsonOutcome) {
		case EARL_PASSED:
			return "N/D";
		case EARL_FAILED:
			return "Falla";
		case EARL_CANNOT_TELL:
			return "N/D";
		case EARL_INAPPLICABLE:
			return "N/A";
		default:
			return "N/T";
		}
	}

    // ODFDOM helpers
    private static OdfTable getSheet(OdfSpreadsheetDocument doc, String sheetName) {
        OdfTable table = doc.getTableByName(sheetName);
        if (table == null) {
            throw new IllegalArgumentException("Sheet/table not found in ODS template: " + sheetName);
        }
        return table;
    }

    private static void clearCell(OdfTable table, String a1) {
        OdfTableCell cell = getCell(table, a1);
        // In ODFDOM, easiest safe "clear" is setting empty string (keeps styling)
        cell.setStringValue("");
    }

    private static void setCellString(OdfTable table, String a1, String value) {
        OdfTableCell cell = getCell(table, a1);
        cell.setStringValue(value != null ? value : "");
    }

    private static OdfTableCell getCell(OdfTable table, String a1) {
        CellRef ref = CellRef.parseA1(a1);
        // OdfTableCell indexing is 0-based:
        return table.getCellByPosition(ref.colIdx, ref.rowIdx);
    }

    /**
     * Minimal A1 parser: "C35" -> col=2, row=34 (0-based)
     */
    private static final class CellRef {
        final int colIdx;
        final int rowIdx;

        private CellRef(int colIdx, int rowIdx) {
            this.colIdx = colIdx;
            this.rowIdx = rowIdx;
        }

        static CellRef parseA1(String a1) {
            if (a1 == null || a1.trim().isEmpty()) {
                throw new IllegalArgumentException("Cell reference is null/empty");
            }
            String s = a1.trim().toUpperCase();

            int i = 0;
            while (i < s.length() && Character.isLetter(s.charAt(i))) i++;
            if (i == 0 || i == s.length()) {
                throw new IllegalArgumentException("Invalid A1 reference: " + a1);
            }

            String colPart = s.substring(0, i);
            String rowPart = s.substring(i);

            int col = 0;
            for (int k = 0; k < colPart.length(); k++) {
                char ch = colPart.charAt(k);
                if (ch < 'A' || ch > 'Z') {
                    throw new IllegalArgumentException("Invalid column in A1 reference: " + a1);
                }
                col = col * 26 + (ch - 'A' + 1);
            }
            int row;
            try {
                row = Integer.parseInt(rowPart);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Invalid row in A1 reference: " + a1, e);
            }
            if (row <= 0) {
                throw new IllegalArgumentException("Row must be >= 1 in A1 reference: " + a1);
            }
            return new CellRef(col - 1, row - 1);
        }
    }
}
