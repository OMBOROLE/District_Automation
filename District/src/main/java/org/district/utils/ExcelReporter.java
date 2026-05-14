package org.district.utils;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.district.pages.SportsPage;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Writes test results into a single Excel file: TestResults.xlsx
 * Each test case gets its own sheet inside that file.
 *
 *   Sheet "Sports Events"      → TC-01 results
 *   Sheet "Movie Languages"    → TC-02 results
 *   Sheet "Sign-In Validation" → TC-03 results
 *
 * How it works:
 *   - Each write method (writeSportsEvents, writeMovieLanguages, writeSignInResult)
 *     adds a sheet to the workbook that is kept in memory.
 *   - saveAndClose() is called once at the end (from SuiteListener) to write the file to disk.
 *
 * Status cell colours:  PASS = green,  FAIL = red,  SKIPPED = gold
 */
public class ExcelReporter {

    private static final Logger log = LogManager.getLogger(ExcelReporter.class);

    // The workbook is kept in memory while tests run, then saved once at the end.
    private static Workbook workbook;
    // Cell styles (colours, fonts, borders) — created once and reused across all sheets.
    private static Styles styles;

    private ExcelReporter() {}

    // ── TC-01 : Sports Events ─────────────────────────────────────────────────

    /** Writes the sports events data into the "Sports Events" sheet. */
    public static synchronized void writeSportsEvents(
            TreeMap<Double, List<SportsPage.SportEvent>> eventsByPrice) {
        try {
            Sheet sheet = createSheet("Sports Events");
            addTitle(sheet, "TC-01  –  Weekend Sports Events (Sorted by Price Ascending)", 4);
            addHeaders(sheet.createRow(2), "Event Name", "Venue", "Price", "Status");

            int rowIndex = 3;

            if (eventsByPrice.isEmpty()) {
                // No events found — write a FAIL row
                Row row = sheet.createRow(rowIndex++);
                addData(row, 0, "No sports events found for the coming weekend");
                addData(row, 1, "-");
                addData(row, 2, "-");
                addStatus(row, 3, false); // FAIL
            } else {
                // Write one row per event
                for (Map.Entry<Double, List<SportsPage.SportEvent>> entry : eventsByPrice.entrySet()) {
                    for (SportsPage.SportEvent event : entry.getValue()) {
                        Row row = sheet.createRow(rowIndex++);
                        addData(row, 0, event.name);
                        addData(row, 1, event.venue.isEmpty() ? "-" : event.venue);
                        addData(row, 2, event.priceText);
                        addStatus(row, 3, true); // PASS
                    }
                }
            }

            // Summary row at the bottom
            long total = 0;
            for (List<SportsPage.SportEvent> list : eventsByPrice.values()) total += list.size();
            addSummary(sheet, rowIndex + 1, "Total Events : " + total, 4);

            autoSize(sheet, 4);
            log.info("Sheet '{}' written ({} events).", sheet.getSheetName(), total);
        } catch (Exception e) {
            log.error("Failed to write Sports Events sheet: {}", e.getMessage());
        }
    }

    /** Writes a SKIPPED row when Sports genre is not available for the city. */
    public static synchronized void writeSportsSkipped(String city) {
        try {
            Sheet sheet = createSheet("Sports Events");
            addTitle(sheet, "TC-01  –  Weekend Sports Events (Sorted by Price Ascending)", 4);
            addHeaders(sheet.createRow(2), "Event Name", "Venue", "Price", "Status");

            Row row = sheet.createRow(3);
            addData(row, 0, "Sports genre not available for city: " + city);
            addData(row, 1, "-");
            addData(row, 2, "-");
            addSkip(row, 3); // SKIPPED

            autoSize(sheet, 4);
            log.info("Sheet '{}' written — SKIPPED (city: {}).", sheet.getSheetName(), city);
        } catch (Exception e) {
            log.error("Failed to write Sports skipped sheet: {}", e.getMessage());
        }
    }

    // ── TC-02 : Movie Languages ───────────────────────────────────────────────

    /** Writes the list of available movie languages into the "Movie Languages" sheet. */
    public static synchronized void writeMovieLanguages(List<String> languages) {
        try {
            Sheet sheet = createSheet("Movie Languages");
            addTitle(sheet, "TC-02  –  Available Movie Languages on district.in", 3);
            addHeaders(sheet.createRow(2), "#", "Language", "Status");

            if (languages.isEmpty()) {
                // No languages found — write a FAIL row
                Row row = sheet.createRow(3);
                addData(row, 0, "-");
                addData(row, 1, "No languages found — selectors may need updating");
                addStatus(row, 2, false); // FAIL
            } else {
                // Write one row per language
                for (int i = 0; i < languages.size(); i++) {
                    Row row = sheet.createRow(3 + i);
                    addData(row, 0, String.valueOf(i + 1));
                    addData(row, 1, languages.get(i));
                    addStatus(row, 2, true); // PASS
                }
            }

            // Summary row at the bottom
            int lastDataRow = languages.isEmpty() ? 3 : 3 + languages.size() - 1;
            addSummary(sheet, lastDataRow + 2, "Total Languages : " + languages.size(), 3);

            autoSize(sheet, 3);
            log.info("Sheet '{}' written ({} languages).", sheet.getSheetName(), languages.size());
        } catch (Exception e) {
            log.error("Failed to write Movie Languages sheet: {}", e.getMessage());
        }
    }

    // ── TC-03 : Sign-In Validation ────────────────────────────────────────────

    /** Writes the sign-in validation result into the "Sign-In Validation" sheet. */
    public static synchronized void writeSignInResult(String mobileNumber, String errorMsg) {
        try {
            Sheet sheet = createSheet("Sign-In Validation");
            addTitle(sheet, "TC-03  –  Mobile Sign-In Validation Error", 3);
            addHeaders(sheet.createRow(2), "Mobile Number", "Error Message", "Status");

            // PASS if an error message was captured, FAIL if nothing was shown
            boolean pass = errorMsg != null && !errorMsg.isEmpty();

            Row row = sheet.createRow(3);
            addData(row, 0, mobileNumber);
            addData(row, 1, pass ? errorMsg : "No error message captured");
            addStatus(row, 2, pass);

            autoSize(sheet, 3);
            log.info("Sheet '{}' written (status: {}).", sheet.getSheetName(), pass ? "PASS" : "FAIL");
        } catch (Exception e) {
            log.error("Failed to write Sign-In Validation sheet: {}", e.getMessage());
        }
    }

    // ── Save to disk ──────────────────────────────────────────────────────────

    /**
     * Writes the workbook to disk as TestResults.xlsx.
     * Called once from SuiteListener.onFinish() after all tests are done.
     */
    public static synchronized void saveAndClose() {
        if (workbook == null) return;
        try {
            String folder = ConfigReader.get("excel.report.dir");
            new File(folder).mkdirs(); // Create folder if it doesn't exist

            String filePath = folder + "/TestResults.xlsx";
            try (FileOutputStream outputStream = new FileOutputStream(filePath)) {
                workbook.write(outputStream);
            }
            workbook.close();
            log.info("Excel saved → {}", filePath);
        } catch (Exception e) {
            log.error("Failed to save TestResults.xlsx: {}", e.getMessage());
        } finally {
            // Reset so the next suite run starts fresh
            workbook = null;
            styles   = null;
        }
    }

    // ── Internal helpers ──────────────────────────────────────────────────────

    /** Returns the shared workbook, creating it if this is the first call. */
    private static Workbook getWorkbook() {
        if (workbook == null) workbook = new XSSFWorkbook();
        return workbook;
    }

    /** Returns the shared cell styles, creating them if this is the first call. */
    private static Styles getStyles() {
        if (styles == null) styles = new Styles(getWorkbook());
        return styles;
    }

    /**
     * Creates a new sheet with the given name.
     * If the name already exists (parallel run with two browsers), the sheet is
     * prefixed with the browser name, e.g. "Edge - Sports Events".
     */
    private static Sheet createSheet(String sheetName) {
        Workbook wb = getWorkbook();
        if (wb.getSheet(sheetName) != null) {
            // Sheet already exists — prefix with browser name to avoid clash
            String browser = DriverFactory.getBrowserName();
            sheetName = Character.toUpperCase(browser.charAt(0))
                      + browser.substring(1)
                      + " - " + sheetName;
        }
        return wb.createSheet(sheetName);
    }

    /** Adds a merged title row (row 0) spanning all columns. */
    private static void addTitle(Sheet sheet, String titleText, int columnCount) {
        Row row = sheet.createRow(0);
        row.setHeightInPoints(22);
        Cell cell = row.createCell(0);
        cell.setCellValue(titleText);
        cell.setCellStyle(getStyles().title);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, columnCount - 1));
    }

    /** Adds a header row with the given column labels. */
    private static void addHeaders(Row row, String... columnLabels) {
        for (int i = 0; i < columnLabels.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(columnLabels[i]);
            cell.setCellStyle(getStyles().header);
        }
    }

    /** Adds a data cell at the given column index. */
    private static void addData(Row row, int columnIndex, String value) {
        Cell cell = row.createCell(columnIndex);
        cell.setCellValue(value);
        cell.setCellStyle(getStyles().data);
    }

    /** Adds a PASS (green) or FAIL (red) status cell. */
    private static void addStatus(Row row, int columnIndex, boolean pass) {
        Cell cell = row.createCell(columnIndex);
        cell.setCellValue(pass ? "PASS" : "FAIL");
        cell.setCellStyle(pass ? getStyles().pass : getStyles().fail);
    }

    /** Adds a SKIPPED (gold) status cell. */
    private static void addSkip(Row row, int columnIndex) {
        Cell cell = row.createCell(columnIndex);
        cell.setCellValue("SKIPPED");
        cell.setCellStyle(getStyles().skip);
    }

    /** Adds a merged summary row (e.g. "Total Events : 5"). */
    private static void addSummary(Sheet sheet, int rowIndex, String text, int columnCount) {
        Row row = sheet.createRow(rowIndex);
        addData(row, 0, text);
        sheet.addMergedRegion(new CellRangeAddress(rowIndex, rowIndex, 0, columnCount - 1));
    }

    /** Auto-sizes all columns and adds a small padding. */
    private static void autoSize(Sheet sheet, int columnCount) {
        for (int i = 0; i < columnCount; i++) {
            sheet.autoSizeColumn(i);
            sheet.setColumnWidth(i, sheet.getColumnWidth(i) + 1024);
        }
    }

    // ── Cell Styles ───────────────────────────────────────────────────────────

    /**
     * Holds all cell styles used in the workbook.
     * Created once when the first sheet is written; reused for all other sheets.
     */
    private static class Styles {
        final CellStyle title;
        final CellStyle header;
        final CellStyle data;
        final CellStyle pass;
        final CellStyle fail;
        final CellStyle skip;

        Styles(Workbook wb) {
            title  = buildTitleStyle(wb);
            header = buildHeaderStyle(wb);
            data   = buildDataStyle(wb);
            pass   = buildStatusStyle(wb, IndexedColors.BRIGHT_GREEN);
            fail   = buildStatusStyle(wb, IndexedColors.RED);
            skip   = buildStatusStyle(wb, IndexedColors.GOLD);
        }

        private CellStyle buildTitleStyle(Workbook wb) {
            CellStyle style = wb.createCellStyle();
            Font font = wb.createFont();
            font.setBold(true);
            font.setFontHeightInPoints((short) 13);
            style.setFont(font);
            style.setAlignment(HorizontalAlignment.CENTER);
            style.setVerticalAlignment(VerticalAlignment.CENTER);
            style.setFillForegroundColor(IndexedColors.LIGHT_BLUE.getIndex());
            style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            return style;
        }

        private CellStyle buildHeaderStyle(Workbook wb) {
            CellStyle style = wb.createCellStyle();
            Font font = wb.createFont();
            font.setBold(true);
            font.setFontHeightInPoints((short) 11);
            style.setFont(font);
            style.setAlignment(HorizontalAlignment.CENTER);
            style.setFillForegroundColor(IndexedColors.CORNFLOWER_BLUE.getIndex());
            style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            addBorders(style);
            return style;
        }

        private CellStyle buildDataStyle(Workbook wb) {
            CellStyle style = wb.createCellStyle();
            style.setWrapText(true);
            addBorders(style);
            return style;
        }

        private CellStyle buildStatusStyle(Workbook wb, IndexedColors color) {
            CellStyle style = wb.createCellStyle();
            Font font = wb.createFont();
            font.setBold(true);
            style.setFont(font);
            style.setAlignment(HorizontalAlignment.CENTER);
            style.setFillForegroundColor(color.getIndex());
            style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            addBorders(style);
            return style;
        }

        private void addBorders(CellStyle style) {
            style.setBorderTop(BorderStyle.THIN);
            style.setBorderBottom(BorderStyle.THIN);
            style.setBorderLeft(BorderStyle.THIN);
            style.setBorderRight(BorderStyle.THIN);
        }
    }
}
