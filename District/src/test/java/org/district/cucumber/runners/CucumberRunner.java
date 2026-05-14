package org.district.cucumber.runners;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;

/**
 * Cucumber runner wired into the TestNG suite via testng.xml.
 * Scenario reporting is handled manually via CucumberHooks → ExtentReportManager,
 * which writes into the shared ExtentReport alongside TC-01 and TC-02.
 */
@CucumberOptions(
        features  = "src/test/resources/features",
        glue      = {
                "org.district.cucumber.steps",
                "org.district.cucumber.hooks"
        },
        plugin    = {
                "pretty",
                "html:test-output/reports/cucumber-report.html",
                "json:test-output/reports/cucumber.json"
        },
        monochrome = true
)
public class CucumberRunner extends AbstractTestNGCucumberTests {
}
