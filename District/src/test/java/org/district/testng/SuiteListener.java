package org.district.testng;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.district.utils.ExcelReporter;
import org.district.utils.ExtentReportManager;
import org.district.utils.ScreenshotUtil;
import org.testng.ISuite;
import org.testng.ISuiteListener;

/**
 * Listens for the start and end of the entire test suite.
 *
 * onStart  → runs before any test starts  (cleans up old screenshots)
 * onFinish → runs after all tests finish  (saves Excel + HTML report to disk)
 *
 * Registered in testng.xml / parallelTest.xml / serialTest.xml under <listeners>.
 */
public class SuiteListener implements ISuiteListener {

    private static final Logger log = LogManager.getLogger(SuiteListener.class);

    /** Called before the first test runs. */
    @Override
    public void onStart(ISuite suite) {
        // Delete old screenshots so the folder only contains screenshots from this run
        ScreenshotUtil.clearAndReset();
        log.info("Suite started: {}", suite.getName());
    }

    /** Called after the last test finishes. */
    @Override
    public void onFinish(ISuite suite) {
        // Save the Excel file to disk (TestResults.xlsx)
        ExcelReporter.saveAndClose();
        // Write the HTML report file to disk (ExtentReport.html)
        ExtentReportManager.flush();
        log.info("Suite finished: {}. Reports saved.", suite.getName());
    }
}
