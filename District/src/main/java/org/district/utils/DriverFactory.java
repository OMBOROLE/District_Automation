package org.district.utils;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;

import java.time.Duration;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Creates and manages the browser (WebDriver).
 *
 * WHY ThreadLocal?
 * When tests run in parallel (Chrome + Edge at the same time), each thread needs
 * its own separate browser. ThreadLocal makes sure each thread gets its own copy
 * of the driver — they don't interfere with each other.
 *
 * How to use:
 *   DriverFactory.getDriver("chrome")  → opens Chrome (or returns the existing one)
 *   DriverFactory.getDriver()          → returns the already-open browser
 *   DriverFactory.quitDriver()         → closes the browser
 */
public class DriverFactory {

    private static final Logger log = LogManager.getLogger(DriverFactory.class);

    // Each thread (browser) gets its own WebDriver stored here.
    private static final ThreadLocal<WebDriver> driverThread  = new ThreadLocal<>();
    // Each thread also stores which browser name it is using.
    private static final ThreadLocal<String>    browserThread = new ThreadLocal<>();

    private DriverFactory() {}

    /** Returns the current browser. If none is open yet, opens Chrome by default. */
    public static WebDriver getDriver() {
        return getDriver("chrome");
    }

    /** Returns the current browser. If none is open yet, opens the requested browser. */
    public static WebDriver getDriver(String browser) {
        if (driverThread.get() == null) {
            // No browser open yet — create one.
            if ("edge".equalsIgnoreCase(browser)) {
                openEdge();
            } else {
                openChrome();
            }
            browserThread.set(browser.toLowerCase());
        }
        return driverThread.get();
    }

    /** Returns the browser name for the current thread: "chrome" or "edge". */
    public static String getBrowserName() {
        String name = browserThread.get();
        return name != null ? name : "chrome";
    }

    /** Returns true if a browser is already open on this thread. */
    public static boolean hasDriver() {
        return driverThread.get() != null;
    }

    /** Closes the browser and cleans up. */
    public static void quitDriver() {
        if (driverThread.get() != null) {
            driverThread.get().quit();
            driverThread.remove();
            browserThread.remove();
            log.info("Browser closed.");
        }
    }

    // ── Open Chrome ───────────────────────────────────────────────────────────

    private static synchronized void openChrome() {
        // WebDriverManager downloads the correct chromedriver automatically.
        WebDriverManager.chromedriver().setup();

        ChromeOptions options = new ChromeOptions();
        options.setExperimentalOption("prefs", blockLocationPopup());
        options.addArguments(commonBrowserArgs());
        // Hide the "Chrome is being controlled by automation" bar.
        options.setExperimentalOption("excludeSwitches", Arrays.asList("enable-automation"));
        options.setExperimentalOption("useAutomationExtension", false);

        ChromeDriver driver = new ChromeDriver(options);

        // Hide the webdriver flag so the website doesn't detect automation.
        driver.executeCdpCommand("Page.addScriptToEvaluateOnNewDocument", Map.of("source",
                "Object.defineProperty(navigator,'webdriver',{get:()=>undefined});" +
                "window.chrome={runtime:{}};"));

        applyWaitSettings(driver);
        driverThread.set(driver);
    }

    // ── Open Edge ─────────────────────────────────────────────────────────────

    private static synchronized void openEdge() {
        EdgeOptions options = new EdgeOptions();
        options.setExperimentalOption("prefs", blockLocationPopup());
        options.addArguments(commonBrowserArgs());
        options.setExperimentalOption("excludeSwitches", Arrays.asList("enable-automation"));
        options.setExperimentalOption("useAutomationExtension", false);

        EdgeDriver driver = new EdgeDriver(options);
        applyWaitSettings(driver);
        driverThread.set(driver);
    }

    // ── Shared settings ───────────────────────────────────────────────────────

    /** Blocks the "Allow location" popup that district.in shows on startup. */
    private static Map<String, Object> blockLocationPopup() {
        Map<String, Object> prefs = new HashMap<>();
        prefs.put("profile.default_content_setting_values.geolocation", 2);
        prefs.put("profile.managed_default_content_settings.geolocation", 2);
        return prefs;
    }

    /** Common browser launch arguments applied to both Chrome and Edge. */
    private static String[] commonBrowserArgs() {
        return new String[]{
            "--start-maximized",
            "--disable-notifications",
            "--disable-blink-features=AutomationControlled",
            "--user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
            "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
        };
    }

    /** Sets how long the browser waits for elements to appear (implicit wait). */
    private static void applyWaitSettings(WebDriver driver) {
        int seconds = Integer.parseInt(ConfigReader.get("implicit.wait"));
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(seconds));
    }
}
