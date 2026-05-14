package org.district.cucumber.steps;

import io.cucumber.java.en.Given;
import org.district.cucumber.context.ScenarioContext;
import org.district.pages.HomePage;
import org.district.utils.ConfigReader;
import org.district.utils.DriverFactory;

/**
 * Step definition for the common "Given" step used in all feature files:
 *   Given the user is on the district.in home page
 *
 * Two cases:
 *  - Browser already open (running inside the full TestNG suite): just go home.
 *  - Browser not open yet (running Cucumber standalone): open site + select city.
 */
public class CommonSteps {

    private final ScenarioContext ctx;

    public CommonSteps(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    @Given("the user is on the district.in home page")
    public void userIsOnHomePage() {
        // Get the existing browser (or open a new one if running standalone)
        ctx.driver   = DriverFactory.getDriver(ConfigReader.get("browser"));
        ctx.homePage = new HomePage(ctx.driver);

        String currentUrl = ctx.driver.getCurrentUrl();

        if (currentUrl != null && currentUrl.contains("district.in")) {
            // The TestNG suite already opened the browser and selected the city.
            // Just navigate back to the home page.
            ctx.homePage.navigateHome();
        } else {
            // Running Cucumber on its own (no TestNG suite) — open fresh.
            ctx.homePage.open();
            ctx.homePage.selectCity();
        }
    }
}
