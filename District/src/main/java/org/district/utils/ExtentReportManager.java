package org.district.utils;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;

/**
 * Manages the Extent HTML report (the detailed test report you open in a browser).
 *
 * How it works:
 *  - One shared ExtentReports instance is created for the whole test suite.
 *  - Each test/scenario creates its own "test node" inside that report.
 *  - ThreadLocal stores one node per thread so parallel tests don't overwrite each other.
 *  - SuiteListener.onFinish() calls flush() to write the HTML file to disk.
 */
public class ExtentReportManager {

    private static final Logger log = LogManager.getLogger(ExtentReportManager.class);

    // The main report object — shared across all tests
    private static ExtentReports report;

    // Each test thread gets its own test node stored here
    private static final ThreadLocal<ExtentTest> currentTest = new ThreadLocal<>();

    // Default suite name (used in the report filename)
    private static String suiteName = "District_Automation_Suite";

    private ExtentReportManager() {}

    /**
     * Sets the suite name so the report filename matches the XML file being run.
     * Called from SuiteListener.onStart().
     * Example: running "parallelTest.xml" → report saved as "parallelTest_ExtentReport.html"
     */
    public static synchronized void setSuiteName(String name) {
        suiteName = name.replaceAll("[^A-Za-z0-9]", "_");
        report    = null; // Reset so next getInstance() creates a fresh report
    }

    /** Returns the shared report instance, creating it if this is the first call. */
    public static synchronized ExtentReports getInstance() {
        if (report == null) {
            // Build the output file path: test-output/reports/<suiteName>_ExtentReport.html
            String basePath  = ConfigReader.get("extent.report.path");
            String reportDir = basePath.substring(0, basePath.lastIndexOf('/'));
            String filePath  = reportDir + "/" + suiteName + "_ExtentReport.html";

            new File(filePath).getParentFile().mkdirs(); // Create folder if needed

            // Configure the HTML report appearance
            ExtentSparkReporter spark = new ExtentSparkReporter(filePath);
            spark.config().setDocumentTitle("District Automation – " + suiteName);
            spark.config().setReportName("district.in  |  " + suiteName.replace("_", " "));
            spark.config().setTheme(Theme.DARK);
            spark.config().setEncoding("UTF-8");

            report = new ExtentReports();
            report.attachReporter(spark);
            report.setSystemInfo("Application", "district.in");
            report.setSystemInfo("Environment", "QA");
            report.setSystemInfo("Suite",       suiteName);
            report.setSystemInfo("Tester",      System.getProperty("user.name"));

            log.info("Extent report will be saved → {}", filePath);
        }
        return report;
    }

    /** Creates a new test node in the report (one per test method or Cucumber scenario). */
    public static ExtentTest createTest(String testName) {
        ExtentTest test = getInstance().createTest(testName);
        currentTest.set(test);
        return test;
    }

    /** Returns the current test node for the running thread. */
    public static ExtentTest getTest() {
        return currentTest.get();
    }

    /** Logs a message (INFO / PASS / FAIL / SKIP) into the current test node. */
    public static void log(Status status, String message) {
        ExtentTest test = currentTest.get();
        if (test != null) test.log(status, message);
    }

    /** Writes the HTML report file to disk. Called once from SuiteListener.onFinish(). */
    public static void flush() {
        if (report != null) report.flush();
    }
}
