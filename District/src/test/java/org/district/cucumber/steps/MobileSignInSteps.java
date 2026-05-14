package org.district.cucumber.steps;

import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.district.cucumber.context.ScenarioContext;
import org.district.pages.LoginPage;
import org.district.utils.ExcelReporter;
import org.testng.Assert;

/**
 * TC-03: Sign in with an invalid mobile number and verify the validation error.
 */
public class MobileSignInSteps {

    private static final Logger log = LogManager.getLogger(MobileSignInSteps.class);
    private final ScenarioContext ctx;
    private String enteredMobileNumber = "";

    public MobileSignInSteps(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    @When("the user clicks the Sign In button")
    public void clickSignIn() {
        ctx.loginPage = new LoginPage(ctx.driver);
        ctx.loginPage.clickSignIn();
    }

    @Then("the mobile number sign-in modal is displayed")
    public void mobileModalIsDisplayed() {
        ctx.loginPage.waitForMobileModal();
        log.info("Mobile sign-in modal confirmed.");
    }

    @When("the user enters invalid mobile number {string}")
    public void enterInvalidMobileNumber(String number) {
        enteredMobileNumber = number;
        ctx.loginPage.enterMobileNumber(number);
    }

    @And("the user clicks Continue")
    public void clickContinue() {
        ctx.loginPage.clickContinue();
    }

    @Then("a validation error message is displayed for the invalid number")
    public void validationErrorIsDisplayed() {
        String msg = ctx.loginPage.getMobileErrorMessage();
        log.info("[TC-03] Validation error: \"{}\"", msg);
        System.out.println("\n  [TC-03] Validation error: \"" + msg + "\"");

        ExcelReporter.writeSignInResult(enteredMobileNumber, msg);

        Assert.assertFalse(msg.isEmpty(),
                "Expected a validation error for invalid mobile number, but none was found.");
    }
}
