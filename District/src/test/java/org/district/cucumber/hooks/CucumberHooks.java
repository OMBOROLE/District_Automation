package org.district.cucumber.hooks;

import com.aventstack.extentreports.Status;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.district.utils.DriverFactory;
import org.district.utils.ExtentReportManager;
import org.district.utils.ScreenshotUtil;
import org.openqa.selenium.WebDriver;

/**
 * Cucumber hooks run automatically before and after each Cucumber scenario.
 *
 * @Before → creates a report node for the scenario
 * @After  → takes a screenshot and logs PASS or FAIL in the report
 *
 * The browser is NOT closed here — it is closed by @AfterTest in BaseTestNG
 * after all tests (including Cucumber) finish.
 */
public class CucumberHooks {

    private static final Logger log = LogManager.getLogger(CucumberHooks.class);

    /** Runs before each Cucumber scenario — sets up the report node. */
    @Before
    public void beforeScenario(Scenario scenario) {
        ExtentReportManager.createTest("[CUCUMBER] " + scenario.getName());
        log.info("SCENARIO STARTED: {}", scenario.getName());
    }

    /** Runs after each Cucumber scenario — captures screenshot and logs result. */
    @After
    public void afterScenario(Scenario scenario) {
        try {
            WebDriver driver = DriverFactory.getDriver();

            // 1. Embed screenshot in Cucumber's own HTML report (cucumber-report.html)
            byte[] screenshotBytes = ScreenshotUtil.captureAsBytes(driver);
            scenario.attach(screenshotBytes, "image/png",
                    scenario.isFailed() ? "Failure Screenshot" : "Pass Screenshot");

            // 2. Embed screenshot in the shared Extent report
            String base64 = ScreenshotUtil.captureAsBase64(driver);
            if (!base64.isEmpty()) {
                ExtentReportManager.getTest().addScreenCaptureFromBase64String(base64,
                        scenario.isFailed() ? "ScenarioFailSS" : "ScenarioPassSS");
            }

            // 3. Save screenshot as a .png file to disk
            String safeName = scenario.getName().replaceAll("[^A-Za-z0-9]", "_");
            ScreenshotUtil.capture(driver, safeName + (scenario.isFailed() ? "_FAIL" : "_PASS"));

        } catch (Exception e) {
            log.warn("Screenshot failed: {}", e.getMessage());
        }

        // Log the scenario result in the Extent report
        if (scenario.isFailed()) {
            ExtentReportManager.log(Status.FAIL, "Scenario FAILED: " + scenario.getName());
            log.error("SCENARIO FAILED: {}", scenario.getName());
        } else {
            ExtentReportManager.log(Status.PASS, "Scenario PASSED");
            log.info("SCENARIO PASSED: {}", scenario.getName());
        }
    }
}
