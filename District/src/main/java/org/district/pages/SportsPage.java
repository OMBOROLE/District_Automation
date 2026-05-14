package org.district.pages;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.district.utils.ConfigReader;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Represents the Events page on district.in, specifically for Sports events.
 * Used in TC-01 to:
 *   1. Apply filter: Date = "This Weekend", Genre = "Sports"
 *   2. Scrape all sports event cards (scrolling the page to load them)
 *   3. Return the events sorted by price (lowest first)
 */
public class SportsPage extends BasePage {

    private static final Logger log = LogManager.getLogger(SportsPage.class);

    // ── Locators (Filter Panel) ───────────────────────────────────────────────

    private static final By FILTERS_BTN = By.xpath(
            "//button[contains(normalize-space(.),'Filters')" +
            " and not(contains(normalize-space(.),'Apply'))" +
            " and not(contains(normalize-space(.),'Clear'))]");

    private static final By DATE_SORT   = By.xpath(
            "//*[normalize-space(.)='Date'][self::label or self::span or self::div or self::p]");

    private static final By GENRE_TAB   = By.xpath(
            "//*[normalize-space(.)='Genre']" +
            "[self::button or self::span or self::div or self::li or self::label]");

    private static final By SPORTS_ITEM = By.xpath(
            "//*[normalize-space(.)='Sports'][self::label or self::span or self::div or self::p]");

    private static final By APPLY_BTN   = By.xpath(
            "//button[contains(normalize-space(.),'Apply Filters')]");

    // ── Locators (Date Chips) ─────────────────────────────────────────────────

    // "This Weekend" chip — shown on weekdays
    private static final By WEEKEND_CHIP = By.xpath(
            "//button[normalize-space(.)='This Weekend'] | " +
            "//*[normalize-space(.)='This Weekend']" +
            "[self::button or self::a or self::span or self::div]");

    // "Today" chip — used when today IS Saturday or Sunday
    private static final By TODAY_CHIP   = By.cssSelector(
            "button[aria-label='Today'][data-district-ui='true']");

    // "Tomorrow" chip — used on Saturday to also scrape Sunday events
    private static final By TOMORROW_CHIP = By.cssSelector(
            "button[aria-label='Tomorrow'][data-district-ui='true']");

    // ── Locators (Event Cards) ────────────────────────────────────────────────

    // Primary card selector — most event links contain "/e/"
    private static final By CARD_PRIMARY  = By.cssSelector("a[href*='/e/']");
    // Fallback card selector — used if primary returns nothing
    private static final By CARD_FALLBACK = By.cssSelector("a[href*='/event']");

    public SportsPage(WebDriver driver) {
        super(driver);
    }

    // ── Public Methods ────────────────────────────────────────────────────────

    /**
     * Opens the filter panel, selects Date sort and Sports genre, applies the filter,
     * then clicks the correct weekend date chip.
     *
     * Returns TRUE if Sports genre was found and filter was applied.
     * Returns FALSE if Sports genre is not available for the selected city — test will be skipped.
     */
    public boolean applyWeekendSportsFilter() {
        // Step 1: Open the filter panel
        waitForClickable(FILTERS_BTN).click();
        sleep(1000);

        // Step 2: Click "Date" to sort by date
        waitForClickable(DATE_SORT).click();
        sleep(600);

        // Step 3: Click "Genre" tab to show genre options
        waitForClickable(GENRE_TAB).click();
        sleep(600);

        // Step 4: Look for "Sports" in the genre list
        // Some cities don't have Sports — if not found within the timeout, return false.
        WebElement sportsOption;
        try {
            sportsOption = wait.until(ExpectedConditions.presenceOfElementLocated(SPORTS_ITEM));
        } catch (TimeoutException e) {
            log.warn("Sports genre not found in filter — skipping test.");
            driver.findElement(By.tagName("body")).sendKeys(Keys.ESCAPE);
            sleep(500);
            return false;
        }

        // Step 5: Click "Sports"
        scrollIntoView(sportsOption);
        sleep(700);
        jsClick(sportsOption);
        sleep(600);

        // Step 6: Click "Apply Filters" button
        waitForClickable(APPLY_BTN).click();
        sleep(1500);

        // Step 7: Click the correct date chip for this weekend
        clickWeekendChip();

        // Step 8: Scroll down a bit so event cards are visible for the screenshot
        ((JavascriptExecutor) driver).executeScript("window.scrollBy(0, 550)");
        sleep(600);

        log.info("Sports filter applied.");
        return true;
    }

    /**
     * Scrapes all sports event cards and returns them sorted by price (lowest first).
     *
     * On Saturday: scrapes Today's events, then clicks Tomorrow and scrapes again,
     * then merges both results. This is needed because Today/Tomorrow chips are
     * mutually exclusive (clicking one deselects the other).
     */
    public TreeMap<Double, List<SportEvent>> scrapeAndSort() {
        // Scrape events visible with the current date chip
        TreeMap<Double, List<SportEvent>> allEvents = scrapeByScrolling();

        // On Saturday, we also need to get Sunday's events separately
        if (LocalDate.now().getDayOfWeek() == DayOfWeek.SATURDAY) {
            jsClick(waitForClickable(TOMORROW_CHIP)); // Switch to Tomorrow (Sunday)
            sleep(1500);
            addAllInto(allEvents, scrapeByScrolling()); // Merge Sunday events in
            log.info("Saturday run: merged Today + Tomorrow events.");
        }

        // Scroll back to top so the screenshot shows the first results
        ((JavascriptExecutor) driver).executeScript("window.scrollTo(0, 0)");
        sleep(500);

        log.info("Price buckets found: {}", allEvents.size());
        return allEvents;
    }

    // ── Private Helpers ───────────────────────────────────────────────────────

    /**
     * Clicks the correct date chip based on what day today is:
     *  - Saturday or Sunday → click "Today"
     *  - Any other day      → click "This Weekend"
     */
    private void clickWeekendChip() {
        DayOfWeek today = LocalDate.now().getDayOfWeek();

        if (today == DayOfWeek.SATURDAY || today == DayOfWeek.SUNDAY) {
            jsClick(waitForClickable(TODAY_CHIP));
            sleep(1200);
        } else {
            waitForClickable(WEEKEND_CHIP).click();
            sleep(1500);
        }
    }

    /**
     * Scrolls the page from top to bottom, reading each event card as it scrolls into view.
     *
     * WHY scroll instead of just reading all cards at once?
     * district.in uses "lazy loading" — cards only render their content (name, venue, price)
     * when they are visible on screen. Reading them before scrolling returns empty text.
     *
     * WHY add to 'seen' only after name is found?
     * Cards below the screen are in the DOM but not rendered yet (empty name).
     * If we mark them as "seen" before their content loads, we'd never read them again.
     * By only marking seen after finding the name, unrendered cards are retried
     * on the next scroll pass when they come into view.
     */
    private TreeMap<Double, List<SportEvent>> scrapeByScrolling() {
        JavascriptExecutor js = (JavascriptExecutor) driver;

        // Start from the top of the page
        js.executeScript("window.scrollTo(0, 0)");
        sleep(800);

        // Track which cards we have already successfully read (by their URL)
        Set<String> seen = new HashSet<>();
        // Results map: price → list of events at that price (sorted by key = price)
        TreeMap<Double, List<SportEvent>> eventsByPrice = new TreeMap<>();
        long previousScrollY = -1;

        // Turn off implicit wait inside the scroll loop for speed
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(0));
        try {
            while (true) {
                // Find all event card links on the current page
                List<WebElement> cards = driver.findElements(CARD_PRIMARY);
                if (cards.isEmpty()) {
                    cards = driver.findElements(CARD_FALLBACK);
                }

                // Read each card
                for (WebElement card : cards) {
                    try {
                        String href = card.getAttribute("href");

                        // Skip cards with no link, or cards we already successfully read
                        if (href == null || href.isEmpty()) continue;
                        if (seen.contains(href)) continue;

                        // Try to get the event name (may be in h5, h4, or h3)
                        String name = extractText(card, "h5");
                        if (name.isEmpty()) name = extractText(card, "h4");
                        if (name.isEmpty()) name = extractText(card, "h3");

                        // If name is still empty, the card hasn't rendered yet — skip for now,
                        // it will be retried on the next scroll pass.
                        if (name.isEmpty()) continue;

                        // Card content is rendered — mark it as seen so we don't read it again
                        seen.add(href);

                        // Extract venue and price from the secondary text spans
                        String venue     = "";
                        String priceText = "";
                        for (WebElement span : card.findElements(
                                By.cssSelector("span[class*='dds-text-secondary']"))) {
                            String text = span.getText().trim();
                            if (text.startsWith("₹") || text.startsWith("Rs")) {
                                priceText = text;
                            } else if (!text.isEmpty() && venue.isEmpty()) {
                                venue = text;
                            }
                        }

                        // Skip if no useful data found beyond the name
                        if (venue.isEmpty() && priceText.isEmpty()) continue;

                        // Parse numeric price for sorting (free = 0, unknown = very large)
                        double price = parsePrice(priceText);

                        // Add to the results map
                        if (!eventsByPrice.containsKey(price)) {
                            eventsByPrice.put(price, new ArrayList<>());
                        }
                        eventsByPrice.get(price).add(new SportEvent(
                                name, venue, price,
                                priceText.isEmpty() ? "N/A" : priceText));

                    } catch (StaleElementReferenceException ignored) {
                        // Card was removed from DOM while we were reading it — safe to ignore
                    }
                }

                // Scroll down by one screen height to load the next batch of cards
                js.executeScript("window.scrollBy(0, window.innerHeight)");
                sleep(1000);

                // If the page didn't scroll (we hit the bottom), stop
                long currentScrollY = ((Number) js.executeScript("return window.pageYOffset")).longValue();
                if (currentScrollY == previousScrollY) break;
                previousScrollY = currentScrollY;
            }
        } finally {
            // Restore the original implicit wait setting
            int implicitWait = Integer.parseInt(ConfigReader.get("implicit.wait"));
            driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(implicitWait));
        }

        long total = 0;
        for (List<SportEvent> list : eventsByPrice.values()) total += list.size();
        log.info("Events scraped this pass: {}", total);
        return eventsByPrice;
    }

    /** Adds all events from 'source' into 'target' (used to merge Saturday + Sunday). */
    private void addAllInto(TreeMap<Double, List<SportEvent>> target,
                            TreeMap<Double, List<SportEvent>> source) {
        for (Map.Entry<Double, List<SportEvent>> entry : source.entrySet()) {
            if (!target.containsKey(entry.getKey())) {
                target.put(entry.getKey(), new ArrayList<>());
            }
            target.get(entry.getKey()).addAll(entry.getValue());
        }
    }

    /** Extracts a numeric price from text like "₹149 onwards" → 149.0 */
    private static final Pattern PRICE_PATTERN = Pattern.compile("\\d+(?:[,.]\\d+)*");

    private double parsePrice(String priceText) {
        if (priceText == null || priceText.isBlank()) return Double.MAX_VALUE;
        if (priceText.toLowerCase().contains("free"))  return 0.0;

        Matcher matcher = PRICE_PATTERN.matcher(priceText);
        if (matcher.find()) {
            try {
                return Double.parseDouble(matcher.group().replace(",", ""));
            } catch (NumberFormatException ignored) {}
        }
        return Double.MAX_VALUE; // Unknown price — put at the end
    }

    // ── Data Class ────────────────────────────────────────────────────────────

    /** Holds the details of one sports event. */
    public static class SportEvent {
        public final String name;
        public final String venue;
        public final String priceText;
        public final double price;

        SportEvent(String name, String venue, double price, String priceText) {
            this.name      = name;
            this.venue     = venue;
            this.price     = price;
            this.priceText = priceText;
        }

        @Override
        public String toString() {
            return String.format("%-48s | %-32s | %s",
                    name, venue.isEmpty() ? "-" : venue, priceText);
        }
    }
}
