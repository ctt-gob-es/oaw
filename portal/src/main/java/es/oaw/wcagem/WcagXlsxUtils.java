package es.oaw.wcagem;

import java.io.File;
import java.io.FileInputStream;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.apache.commons.io.FileUtils;
import org.apache.poi.poifs.crypt.HashAlgorithm;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.usermodel.XSSFFormulaEvaluator;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;


import es.inteco.plugin.dao.DataBaseManager;
import es.inteco.rastreador2.actionform.semillas.PlantillaForm;
import es.inteco.rastreador2.dao.plantilla.PlantillaDAO;

/**
 * The Class WcagXlsxUtils.
 * 
 * Generates an ods
 * 
 */
public final class WcagXlsxUtils {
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
		PlantillaForm plantilla = PlantillaDAO.findByType(DataBaseManager.getConnection(), "xlsx");
		if (plantilla != null && plantilla.getDocumento() != null && plantilla.getDocumento().length > 0) {
			File f = File.createTempFile("tmp_template", ".xlsx");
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
	public static Workbook generateXlsx(final WcagEmReport report, boolean pdfActive) throws Exception {
		// Get file from database
		File inputFile = getOdsTemplate();
		FileInputStream inputStream = new FileInputStream(inputFile);
		XSSFWorkbook workbook = new XSSFWorkbook(inputStream);
		// Load template
		final Sheet sheetAmbit = workbook.getSheet("01.Definición de ámbito");
		DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyy");
		CellReference ref = new CellReference("C35");
		Row r = sheetAmbit.getRow(ref.getRow());
		Cell c = r.getCell(ref.getCol());
		c.setCellValue(fmt.format(OffsetDateTime.now(ZoneId.of("Europe/Madrid"))));
		// filt techs
		final Sheet sheetTech = workbook.getSheet("02.Tecnologías");
		ref = new CellReference("C9");
		r = sheetTech.getRow(ref.getRow());
		c = r.getCell(ref.getCol());
		c.setCellValue("Sí");
		ref = new CellReference("C12");
		r = sheetTech.getRow(ref.getRow());
		c = r.getCell(ref.getCol());
		c.setCellValue("Sí");
		ref = new CellReference("C13");
		r = sheetTech.getRow(ref.getRow());
		c = r.getCell(ref.getCol());
		c.setCellValue("Sí");
		int resultsProcessed = 0;
		// Fill webpages
		Sheet sampleSheet = workbook.getSheet("03.Muestra");
		int initRow = 8; // Initial rowcount
		final List<Webpage> webpageList = report.getGraph().get(0).getStructuredSample().getWebpage();
		final List<NoWebpage> nowebpageList = report.getGraph().get(0).getStructuredSample().getNoWebpage();
		final int totalNonPages = nowebpageList.size();
		final int totalWebPages = webpageList.size();
		fillNotTell(workbook, totalWebPages < MAX_PAGES ? totalWebPages : MAX_PAGES, totalNonPages < MAX_PAGES ? totalNonPages : MAX_PAGES);
		for (Webpage webpage : webpageList) {
			if (resultsProcessed < MAX_PAGES) {
				resultsProcessed++;
				sampleSheet.getRow(initRow - 1).getCell(2).setCellValue(webpage.getTitle());
				sampleSheet.getRow(initRow - 1).getCell(3).setCellValue("Página Web");
				sampleSheet.getRow(initRow - 1).getCell(4).setCellValue("");
				sampleSheet.getRow(initRow - 1).getCell(5).setCellValue(webpage.getSource());
				initRow++;
			}
		}
		for (NoWebpage nowebpage : nowebpageList) {
			if (resultsProcessed < MAX_PAGES) {
				resultsProcessed++;
				sampleSheet.getRow(initRow - 1).getCell(2).setCellValue(nowebpage.getTitle());
				sampleSheet.getRow(initRow - 1).getCell(3).setCellValue("Documento no web");
				sampleSheet.getRow(initRow - 1).getCell(4).setCellValue("");
				sampleSheet.getRow(initRow - 1).getCell(5).setCellValue(nowebpage.getSource());
				initRow++;
			}
		}
		// Fill results
		final Sheet sheetR9 = workbook.getSheet("R9.Web");
		final Sheet sheetR10 = workbook.getSheet("R10.Documentos no web");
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
		setNoWebPages(sheetR10, nowebpageList.size(), pdfActive);
		XSSFFormulaEvaluator.evaluateAllFormulaCells(workbook);
		// lock workbook
		for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
			XSSFSheet tmpSheet = (workbook.getSheetAt(i));
			tmpSheet.setForceFormulaRecalculation(true);
			tmpSheet.protectSheet("OaW2020");
		}
		workbook.setForceFormulaRecalculation(true);
		workbook.setWorkbookPassword("OaW2020", HashAlgorithm.sha512);
		workbook.lockStructure();
		return workbook;
	}

	private static void setNoWebPages(Sheet sheetR10, int numElements, boolean pdfActive) {
		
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
	 * Extracted.
	 *
	 * @param sheet        the sheet
	 * @param auditResult  the audit result
	 * @param initRowValue the init row value
	 */
	private static void fillResult(final Sheet sheet, AuditResult auditResult, final int initRowValue) {
		int initRow = initRowValue;
		int resultsProcessed = 0;
		for (HasPart hasPart : auditResult.getHasPart()) {
			if (resultsProcessed < MAX_PAGES) {
				String doc = (String) hasPart.getAdditionalProperties().get("Document");
				
				if (!doc.contains("pdf")){
					final Cell cell = sheet.getRow(initRow - 1).getCell(3);
					cell.setCellFormula(null);
					cell.setCellValue(odsOutcome(hasPart.getResult().getOutcome()));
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
	private static void fillResultPdf(final Sheet sheet, AuditResult auditResult, final int initRowValue) {
		int initRow = initRowValue;
		int resultsProcessed = 0;
		for (HasPart hasPart : auditResult.getHasPart()) {
			if (resultsProcessed < MAX_PAGES) {
				String doc = (String) hasPart.getAdditionalProperties().get("Document");
				if (doc.contains("pdf")){
					final Cell cell = sheet.getRow(initRow - 1).getCell(3);
					cell.setCellFormula(null);
					cell.setCellValue(odsOutcome(hasPart.getResult().getOutcome()));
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
	private static void fillResultNoWeb(final Sheet sheet, int numNoWebPages, final int initRowValue, String defaultValue) {
		int initRow = initRowValue;
		int resultsProcessed = 0;
		for (int i = 0; i < numNoWebPages; i++) {
			if (resultsProcessed < MAX_PAGES) {
				final Cell cell = sheet.getRow(initRow - 1).getCell(3);
				cell.setCellFormula(null);
				cell.setCellValue(defaultValue);
				resultsProcessed++;
				initRow++;
			}
		}
	}

	/**
	 * Fill not tell.
	 *
	 * @param workbook   the workbook
	 * @param totalPages the total pages
	 */
	private static void fillNotTell(final Workbook workbook, final int totalWebPages, final int totalNonWebPages) {
		final Sheet sheetR5 = workbook.getSheet("R5.Genéricos");
		int tableRowIndex = 19;
		while (tableRowIndex <= 129) {
			for (int i = 0; i < totalWebPages; i++) {
				final Cell cell = sheetR5.getRow(i + tableRowIndex - 1).getCell(3);
//				cell.setCellFormula(null);
				cell.setCellValue("N/T");
			}
			tableRowIndex = tableRowIndex + 38;
		}
		final Sheet sheetR6 = workbook.getSheet("R6.Voz");
		tableRowIndex = 19;
		while (tableRowIndex <= 737) {
			for (int i = 0; i < totalWebPages; i++) {
				final Cell cell = sheetR6.getRow(i + tableRowIndex - 1).getCell(3);
//				cell.setCellFormula(null);
				cell.setCellValue("N/T");
			}
			tableRowIndex = tableRowIndex + 38;
		}
		final Sheet sheetR9 = workbook.getSheet("R9.Web");
		tableRowIndex = 19;
		while (tableRowIndex <= 1915) {
			for (int i = 0; i < totalWebPages; i++) {
				final Cell cell = sheetR9.getRow(i + tableRowIndex - 1).getCell(3);
//				cell.setCellFormula(null);
				cell.setCellValue("N/T");
			}
			tableRowIndex = tableRowIndex + 38;
		}
		final Sheet sheet10 = workbook.getSheet("R10.Documentos no web");
		tableRowIndex = 19;
		while (tableRowIndex <= 1725) {
			for (int i = 0; i < totalNonWebPages; i++) {
				final Cell cell = sheet10.getRow(i + tableRowIndex - 1).getCell(3);
//				cell.setCellFormula(null);
				cell.setCellValue("N/T");
			}
			tableRowIndex = tableRowIndex + 38;
		}
		final Sheet sheetR11 = workbook.getSheet("R11.Software");
		tableRowIndex = 19;
		while (tableRowIndex <= 243) {
			for (int i = 0; i < totalWebPages; i++) {
				final Cell cell = sheetR11.getRow(i + tableRowIndex - 1).getCell(3);
				cell.setCellFormula(null);
//				cell.setCellType(CellType.STRING);
				cell.setCellValue("N/T");
			}
			tableRowIndex = tableRowIndex + 38;
		}
		final Sheet sheetR12 = workbook.getSheet("R12.ServiciosApoyo");
		tableRowIndex = 19;
		while (tableRowIndex <= 205) {
			for (int i = 0; i < totalWebPages; i++) {
				final Cell cell = sheetR12.getRow(i + tableRowIndex - 1).getCell(3);
				cell.setCellFormula(null);
//				cell.setCellType(CellType.STRING);
				cell.setCellValue("N/T");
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
}
