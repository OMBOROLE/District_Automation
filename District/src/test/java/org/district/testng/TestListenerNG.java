package org.district.testng;

import com.aventstack.extentreports.Status;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.district.utils.DriverFactory;
import org.district.utils.ExtentReportManager;
import org.district.utils.ScreenshotUtil;
import org.openqa.selenium.WebDriver;
import org.testng.ITestListener;
import org.testng.ITestResult;

/**
 * Listens to individual test method results (pass / fail / skip).
 *
 * For each TestNG test it:
 *  - onTestStart   → creates a new node in the Extent report
 *  - onTestSuccess → attaches a screenshot and logs PASS
 *  - onTestFailure → attaches a screenshot and logs FAIL + error message
 *  - onTestSkipped → attaches a screenshot and logs SKIP
 *
 * NOTE: Cucumber scenarios are handled separately by CucumberHooks — we skip them
 * here to avoid creating duplicate empty nodes in the report.
 *
 * Registered automatically via @Listeners(TestListenerNG.class) in BaseTestNG.
 */
public class TestListenerNG implements ITestListener {

    private static final Logger log = LogManager.getLogger(TestListenerNG.class);

    @Override
    public void onTestStart(ITestResult result) {
        if (isCucumberTest(result)) return; // Handled by CucumberHooks

        // Create a new report node named "[CHROME] methodName" or "[EDGE] methodName"
        String browser  = DriverFactory.getBrowserName().toUpperCase();
        String testName = "[" + browser + "] " + result.getMethod().getMethodName();
        ExtentReportManager.createTest(testName);
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        if (isCucumberTest(result)) return;

        attachScreenshot(result.getMethod().getMethodName() + "_PassSS", "PassSS");
        ExtentReportManager.log(Status.PASS, "Test PASSED");
        log.info("✔ TEST PASSED  : {}", result.getMethod().getMethodName());
    }

    @Override
    public void onTestFailure(ITestResult result) {
        if (isCucumberTest(result)) return;

        attachScreenshot(result.getMethod().getMethodName() + "_FailSS", "FailSS");
        ExtentReportManager.log(Status.FAIL, "Test FAILED: " + result.getThrowable());
        log.error("✘ TEST FAILED  : {} – {}", result.getMethod().getMethodName(),
                result.getThrowable().getMessage());
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        if (isCucumberTest(result)) return;

        attachScreenshot(result.getMethod().getMethodName() + "_SkipSS", "SkipSS");
        ExtentReportManager.log(Status.SKIP, "Test SKIPPED");
        log.warn("⏭ TEST SKIPPED : {}", result.getMethod().getMethodName());
    }

    /**
     * Returns true if this result belongs to a Cucumber scenario (not a plain TestNG test).
     * Cucumber runs its scenarios internally as TestNG @Test methods inside
     * AbstractTestNGCucumberTests — we detect that here to avoid duplicate report nodes.
     */
    private boolean isCucumberTest(ITestResult result) {
        return io.cucumber.testng.AbstractTestNGCucumberTests.class
                .isAssignableFrom(result.getTestClass().getRealClass());
    }

    /** Takes a screenshot, saves it to disk, and attaches it to the current report node. */
    private void attachScreenshot(String diskFileName, String reportLabel) {
        try {
            WebDriver driver = DriverFactory.getDriver();
            ScreenshotUtil.capture(driver, diskFileName);

            String base64 = ScreenshotUtil.captureAsBase64(driver);
            if (!base64.isEmpty()) {
                ExtentReportManager.getTest().addScreenCaptureFromBase64String(base64, reportLabel);
            }
        } catch (Exception e) {
            log.warn("Screenshot failed for '{}': {}", diskFileName, e.getMessage());
        }
    }
}
