package org.district.pages;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.*;

import java.util.*;

/**
 * Represents the Movies page on district.in.
 * Used in TC-02 to collect all available movie language options from the filter panel.
 *
 * Steps used in the test:
 *   1. openFiltersAndLanguageTab()  → opens filter panel and clicks Language tab
 *   2. collectLanguages()           → reads all language names from the panel
 *   3. closeFilterPanel()           → closes the filter panel
 */
public class MoviesPage extends BasePage {

    private static final Logger log = LogManager.getLogger(MoviesPage.class);

    // ── Locators ──────────────────────────────────────────────────────────────

    // The "Filters" button on the Movies page (not the Apply/Clear buttons inside the panel)
    private static final By FILTERS_BTN = By.xpath(
            "//button[contains(normalize-space(.),'Filters')" +
            " and not(contains(normalize-space(.),'Apply'))" +
            " and not(contains(normalize-space(.),'Clear'))]");

    // The "Language" tab inside the filter panel
    private static final By LANG_TAB = By.xpath(
            "//*[normalize-space(.)='Language']" +
            "[self::button or self::span or self::div or self::li]");

    // Each language label inside the filter panel (e.g. "Hindi", "English", "Tamil")
    private static final By LANG_LABEL_SPAN = By.cssSelector(
            "span.dds-text-base.dds-font-semibold.dds-text-primary.dds-leading-normal");

    public MoviesPage(WebDriver driver) {
        super(driver);
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    /** Opens the filter panel and clicks the Language tab so language options are visible. */
    public void openFiltersAndLanguageTab() {
        waitForClickable(FILTERS_BTN).click();
        sleep(800);

        waitForClickable(LANG_TAB).click();
        sleep(600);
    }

    /** Reads all language names visible in the filter panel and returns them as a list. */
    public List<String> collectLanguages() {
        List<String> languages = new ArrayList<>();

        for (WebElement span : driver.findElements(LANG_LABEL_SPAN)) {
            String text = span.getText().trim();
            // Only keep non-empty, alphabetic, non-duplicate entries
            if (!text.isEmpty() && text.matches("[A-Za-z]+") && !languages.contains(text)) {
                languages.add(text);
            }
        }

        log.info("Languages collected ({}): {}", languages.size(), languages);
        return languages;
    }

    /** Closes the filter panel by pressing Escape. */
    public void closeFilterPanel() {
        driver.findElement(By.tagName("body")).sendKeys(Keys.ESCAPE);
        sleep(500);
    }
}
