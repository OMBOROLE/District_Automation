package org.district.pages;

import org.district.utils.ConfigReader;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Base class for all Page classes (HomePage, SportsPage, MoviesPage, etc.).
 * Contains helper methods that every page can use — like clicking, waiting, scrolling.
 * All page classes extend this class so they don't have to repeat these helpers.
 */
public abstract class BasePage {

    protected final WebDriver     driver;
    protected final WebDriverWait wait;  // Used to wait for elements to appear

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        int seconds = Integer.parseInt(ConfigReader.get("explicit.wait"));
        this.wait   = new WebDriverWait(driver, Duration.ofSeconds(seconds));
    }

    /**
     * Waits until the element is visible and clickable, then returns it.
     * This prevents "element not interactable" errors when the page is still loading.
     */
    protected WebElement waitForClickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    /**
     * Clicks an element using JavaScript instead of the normal Selenium click.
     * Useful when normal click fails due to overlapping elements or animations.
     */
    protected void jsClick(WebElement element) {
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
    }

    /**
     * Scrolls the page so that the element is centered on screen.
     * Useful before clicking elements that are off-screen.
     */
    protected void scrollIntoView(WebElement element) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block:'center',behavior:'smooth'});", element);
    }

    /**
     * Finds a child element inside 'parent' using a CSS selector and returns its text.
     * Returns an empty string if the child element is not found (instead of throwing an error).
     * Example: extractText(card, "h5") → gets text of the h5 tag inside 'card'
     */
    protected String extractText(WebElement parent, String cssSelector) {
        try {
            return parent.findElement(By.cssSelector(cssSelector)).getText().trim();
        } catch (NoSuchElementException e) {
            return "";
        }
    }

    /**
     * Scrolls the page to the very bottom to load all lazy-loaded content,
     * then scrolls back to the top.
     */
    protected void scrollToBottom() {
        JavascriptExecutor js   = (JavascriptExecutor) driver;
        long previousHeight     = 0;

        for (int i = 0; i < 12; i++) {
            js.executeScript("window.scrollTo(0, document.body.scrollHeight)");
            sleep(1200);
            long currentHeight = (Long) js.executeScript("return document.body.scrollHeight");
            if (currentHeight == previousHeight) break; // No more content loaded — stop
            previousHeight = currentHeight;
        }

        js.executeScript("window.scrollTo(0, 0)"); // Go back to top
    }

    /** Pauses execution for the given number of milliseconds. */
    protected void sleep(long milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException ignored) {}
    }
}
