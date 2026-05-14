package org.district.testng;

import com.aventstack.extentreports.Status;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.district.pages.MoviesPage;
import org.district.utils.ExcelReporter;
import org.district.utils.ExtentReportManager;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;

/**
 * TC-02: Navigate to Movies on district.in, extract all language filter options into a List.
 */
public class MovieLanguagesTest extends BaseTestNG {

    private static final Logger log = LogManager.getLogger(MovieLanguagesTest.class);

    @Test(description = "TC-02: Extract all available movie languages into a List")
    public void extractAndDisplayMovieLanguages() {
        homePage.goToMovies();

        MoviesPage moviesPage = new MoviesPage(driver);

        // Open filter panel and switch to Language tab, then screenshot while it is open
        moviesPage.openFiltersAndLanguageTab();
        logScreenshot("LanguageFilterSS");
        ExtentReportManager.log(Status.INFO, "Filter panel open with Language tab selected.");

        List<String> languages = moviesPage.collectLanguages();
        moviesPage.closeFilterPanel();

        // Write Excel before asserting — sheet is always present even if test fails
        ExcelReporter.writeMovieLanguages(languages);

        Assert.assertFalse(languages.isEmpty(),
                "No movie languages found — selectors may need updating.");

        // Assert every entry is a non-blank alphabetic string
        for (String lang : languages) {
            Assert.assertFalse(lang.isBlank(), "A blank language entry was collected.");
            Assert.assertTrue(lang.matches("[A-Za-z]+"),
                    "Non-alphabetic language entry: " + lang);
        }

        System.out.println("\n  ── Movie Languages Available ──");
        for (int i = 0; i < languages.size(); i++) {
            System.out.printf("  %2d. %s%n", i + 1, languages.get(i));
        }
        System.out.println("  Total: " + languages.size() + " language(s)\n");

        log.info("Languages ({}): {}", languages.size(), languages);
        ExtentReportManager.log(Status.INFO, "Languages extracted: " + languages);
        ExtentReportManager.log(Status.PASS, "Extracted " + languages.size() + " language(s).");
    }
}
