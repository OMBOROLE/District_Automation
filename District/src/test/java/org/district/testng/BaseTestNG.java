package org.district.testng;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.district.pages.HomePage;
import org.district.utils.DriverFactory;
import org.district.utils.ExtentReportManager;
import org.district.utils.ScreenshotUtil;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.*;

/**
 * Base class that all TestNG test classes extend (SportsEventsTest, MovieLanguagesTest).
 *
 * Browser lifecycle:
 *   @BeforeTest  → opens the browser ONCE for all tests in a <test> block, selects the city
 *   @BeforeClass → gives each test class its own reference to the already-open driver
 *   @AfterTest   → closes the browser after all tests in the <test> block are done
 *
 * The browser name comes from the XML parameter: <parameter name="browser" value="chrome"/>
 * Defaults to "chrome" if not specified.
 *
 * @Listeners registers TestListenerNG to automatically handle pass/fail/skip reporting.
 */
@Listeners(TestListenerNG.class)
public abstract class BaseTestNG {

    private static final Logger log = LogManager.getLogger(BaseTestNG.class);

    // Available to every test class that extends this
    protected WebDriver driver;
    protected HomePage  homePage;

    /**
     * Opens the browser and navigates to district.in — runs once per <test> block.
     *
     * @Optional("chrome") means if the XML doesn't specify a browser, Chrome is used.
     *
     * WHY hasDriver() check?
     * TestNG fires @BeforeTest once for each test class that inherits it.
     * If two test classes (SportsEventsTest + MovieLanguagesTest) are in the same
     * <test> block, this would run twice and open two browsers. The check prevents that.
     */
    @BeforeTest(alwaysRun = true)
    @Parameters("browser")
    public void openBrowser(@Optional("chrome") String browser) {
        if (DriverFactory.hasDriver()) return; // Browser already open — skip

        WebDriver d    = DriverFactory.getDriver(browser);
        HomePage  home = new HomePage(d);
        home.open();
        home.selectCity();
        log.info("Browser '{}' ready — city selected.", browser);
    }

    /**
     * Gives this test class its own driver and homePage references.
     * Runs before each test class — the browser is already open, we just wire it up.
     */
    @BeforeClass(alwaysRun = true)
    public void setUp() {
        driver   = DriverFactory.getDriver();
        homePage = new HomePage(driver);
    }

    /** Closes the browser after all tests in the <test> block are done. */
    @AfterTest(alwaysRun = true)
    public void closeBrowser() {
        DriverFactory.quitDriver();
    }

    /**
     * Takes a screenshot at the current moment and attaches it to the Extent report.
     * Also saves the PNG file to disk.
     * Call this at key moments in your test (e.g. after a filter is applied, after results load).
     */
    protected void logScreenshot(String label) {
        try {
            ScreenshotUtil.capture(driver, label);
            String base64 = ScreenshotUtil.captureAsBase64(driver);
            if (!base64.isEmpty()) {
                ExtentReportManager.getTest().addScreenCaptureFromBase64String(base64, label);
            }
        } catch (Exception e) {
            log.warn("Could not capture screenshot '{}': {}", label, e.getMessage());
        }
    }
}
