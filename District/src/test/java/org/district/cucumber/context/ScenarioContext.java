package org.district.cucumber.context;

import org.district.pages.HomePage;
import org.district.pages.LoginPage;
import org.openqa.selenium.WebDriver;

/**
 * Shared mutable state injected by PicoContainer into every step-definition
 * class within the same Cucumber scenario. A fresh instance is created per scenario.
 */
public class ScenarioContext {
    public WebDriver  driver;
    public HomePage   homePage;
    public LoginPage  loginPage;
}
