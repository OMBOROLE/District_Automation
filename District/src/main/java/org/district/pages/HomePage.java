package org.district.pages;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.district.utils.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Represents the district.in home page.
 * Handles: opening the site, selecting the city, and navigating to Movies / Events.
 */
public class HomePage extends BasePage {

    private static final Logger log = LogManager.getLogger(HomePage.class);

    // ── Locators (how we find elements on the page) ───────────────────────────

    // The location button shown in the top-left (e.g. "Select Location" or city name)
    private static final By LOCATION_BTN = By.cssSelector("button[data-district-ui='true']");

    // The search box inside the city picker popup
    private static final By CITY_SEARCH  = By.cssSelector(
            "input[placeholder*='city' i], input[placeholder*='locality' i]");

    // "Events" link in the top navigation bar
    private static final By EVENTS_NAV   = By.xpath(
            "//*[normalize-space(.)='Events'][self::a or self::button or self::span or self::li]");

    // "Movies" link in the top navigation bar
    private static final By MOVIES_NAV   = By.xpath(
            "//*[normalize-space(.)='Movies'][self::a or self::button or self::span or self::li]");

    public HomePage(WebDriver driver) {
        super(driver);
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    /** Opens the district.in website. */
    public void open() {
        driver.get(ConfigReader.get("base.url"));
        sleep(2000); // Wait for the page to fully load
    }

    /**
     * Selects the target city (from config.properties → target.city).
     * Steps: click location button → type city name → click matching result.
     */
    public void selectCity() {
        String city = ConfigReader.get("target.city");

        // Step 1: Click the location button to open the city picker
        waitForClickable(LOCATION_BTN).click();
        sleep(800);

        // Step 2: Type the city name in the search box
        WebElement searchBox = new WebDriverWait(driver, Duration.ofSeconds(8))
                .until(ExpectedConditions.visibilityOfElementLocated(CITY_SEARCH));
        searchBox.clear();
        searchBox.sendKeys(city);
        sleep(1000);

        // Step 3: Click the matching city suggestion from the dropdown
        By cityOption = By.xpath(
                "//button[@aria-label='" + city + "'] | " +
                "//*[normalize-space(text())='" + city + "']" +
                "[self::span or self::p or self::div or self::a or self::li or self::button]");
        new WebDriverWait(driver, Duration.ofSeconds(6))
                .until(ExpectedConditions.elementToBeClickable(cityOption))
                .click();

        sleep(2000);
        log.info("City '{}' selected.", city);
    }

    /** Clicks "Events" in the navigation bar. */
    public void goToEvents() {
        waitForClickable(EVENTS_NAV).click();
        sleep(1500);
    }

    /** Clicks "Movies" in the navigation bar. */
    public void goToMovies() {
        waitForClickable(MOVIES_NAV).click();
        sleep(1500);
    }

    /** Goes back to the home page by loading the base URL directly. */
    public void navigateHome() {
        driver.get(ConfigReader.get("base.url"));
        sleep(1500);
    }
}
