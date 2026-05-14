package org.district.pages;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public class LoginPage extends BasePage {

    private static final Logger log = LogManager.getLogger(LoginPage.class);

    // Header sign-in button — a button or role=button wrapping a rounded-full avatar div
    private static final By SIGN_IN_CIRCLE = By.xpath(
            "//*[self::button or @role='button']" +
            "[.//*[contains(@class,'dds-rounded-full')" +
            " and contains(@class,'dds-bg-gray')]]");

    private static final By MOBILE_INPUT = By.cssSelector(
            "input[type='tel'], input[placeholder*='mobile' i], " +
            "input[placeholder*='number' i], input[name='mobileNumber']");

    private static final By CONTINUE_BTN = By.xpath(
            "//button[normalize-space(.)='Continue']" +
            " | //button[contains(normalize-space(.),'Continue')]");

    // district.in uses dds-text-red-* for inline field errors; CSS sibling
    // combinators catch <p>/<span> placed directly after the tel input.
    private static final By MOBILE_ERROR = By.cssSelector(
            "[class*='dds-text-red'], [class*='dds-color-red'], " +
            "[class*='dds-error'], [class*='dds-warning'], " +
            "p[class*='error' i], span[class*='error' i], div[class*='error' i], " +
            "[role='alert'], [aria-live='assertive'], [aria-live='polite'], " +
            "input[type='tel'] ~ p, input[type='tel'] ~ span, " +
            "input[name='mobileNumber'] ~ p, input[name='mobileNumber'] ~ span");

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public void clickSignIn() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(ExpectedConditions.elementToBeClickable(SIGN_IN_CIRCLE))
                    .click();
            log.info("Sign-in button clicked.");
        } catch (TimeoutException e) {
            log.warn("XPath failed, trying JS fallback.");
            jsClickSignInFallback();
        }
        sleep(1200);
    }

    // getAttribute('class') is used instead of el.className to avoid
    // SVGAnimatedString on SVG children (which has no .includes() method).
    private void jsClickSignInFallback() {
        Boolean clicked = (Boolean) ((JavascriptExecutor) driver).executeScript(
                "const el = Array.from(document.querySelectorAll('button,[role=\"button\"]'))" +
                "  .find(b => {" +
                "    const r = b.getBoundingClientRect();" +
                "    if (r.top < 0 || r.top >= 90 || r.height <= 0) return false;" +
                "    return Array.from(b.querySelectorAll('*')).some(c =>" +
                "      (c.getAttribute('class') || '').includes('rounded-full'));" +
                "  });" +
                "if (el) { el.click(); return true; } return false;");
        if (!Boolean.TRUE.equals(clicked)) {
            throw new NoSuchElementException("Sign-in button not found via JS fallback.");
        }
        log.info("Sign-in button clicked via JS fallback.");
    }

    public WebElement waitForMobileModal() {
        WebElement input = new WebDriverWait(driver, Duration.ofSeconds(10))
                .until(ExpectedConditions.visibilityOfElementLocated(MOBILE_INPUT));
        log.info("Mobile sign-in modal visible.");
        return input;
    }

    public void enterMobileNumber(String number) {
        WebElement input = waitForMobileModal();
        input.clear();
        input.sendKeys(number);
        sleep(500);
        log.info("Mobile number entered: {}", number);
    }

    public void clickContinue() {
        waitForClickable(CONTINUE_BTN).click();
        sleep(1500);
        log.info("Continue clicked.");
    }

    public String getMobileErrorMessage() {
        try {
            String msg = new WebDriverWait(driver, Duration.ofSeconds(8))
                    .until(ExpectedConditions.visibilityOfElementLocated(MOBILE_ERROR))
                    .getText().trim();
            log.info("Validation error: \"{}\"", msg);
            return msg;
        } catch (TimeoutException e) {
            String msg = (String) ((JavascriptExecutor) driver).executeScript(
                    "function t(el){ return el ? el.textContent.trim() : ''; }" +
                    // 1. dds red / error colour classes
                    "let el = document.querySelector('[class*=\"dds-text-red\"],[class*=\"dds-color-red\"],[class*=\"dds-error\"],[class*=\"dds-warning\"]');" +
                    "if (el && t(el)) return t(el);" +
                    // 2. generic error / alert attributes
                    "el = document.querySelector('[class*=error],[class*=Error],[class*=warning],[role=alert],[aria-live=assertive],[aria-live=polite]');" +
                    "if (el && t(el)) return t(el);" +
                    // 3. walk siblings of the tel input
                    "const inp = document.querySelector(\"input[type='tel'],input[name='mobileNumber']\");" +
                    "if (inp) {" +
                    "  for (let s = inp.nextElementSibling; s; s = s.nextElementSibling)" +
                    "    if ((s.tagName==='P'||s.tagName==='SPAN') && t(s)) return t(s);" +
                    "  const p = inp.closest('form,div') && inp.closest('form,div').querySelector('p,span');" +
                    "  if (p && t(p)) return t(p);" +
                    "}" +
                    "return '';");
            log.warn("Explicit wait timed out. JS fallback: \"{}\"", msg);
            return msg != null ? msg : "";
        }
    }
}
