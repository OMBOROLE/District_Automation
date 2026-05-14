package org.district.testng;

import com.aventstack.extentreports.Status;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.district.pages.SportsPage;
import org.district.utils.ConfigReader;
import org.district.utils.ExcelReporter;
import org.district.utils.ExtentReportManager;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * TC-01: Fetch weekend sports events from district.in, sorted by lowest price first.
 */
public class SportsEventsTest extends BaseTestNG {

    private static final Logger log = LogManager.getLogger(SportsEventsTest.class);

    @Test(description = "TC-01: Weekend sports events sorted by lowest price")
    public void fetchWeekendSportsEventsSortedByPrice() {
        LocalDate saturday = LocalDate.now().with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
        String weekendInfo = saturday.format(DateTimeFormatter.ofPattern("dd-MMM-yyyy")) +
                " (Sat)  &  " +
                saturday.plusDays(1).format(DateTimeFormatter.ofPattern("dd-MMM-yyyy")) + " (Sun)";
        ExtentReportManager.log(Status.INFO, "Weekend: " + weekendInfo);

        homePage.goToEvents();

        SportsPage sportsPage = new SportsPage(driver);
        boolean sportsAvailable = sportsPage.applyWeekendSportsFilter();

        // Sports genre absent for this city — record and skip gracefully.
        if (!sportsAvailable) {
            String city = ConfigReader.get("target.city");
            String msg  = "Sports genre not available in filter for city: " + city;
            logScreenshot("FilterOpenSS");
            ExtentReportManager.log(Status.SKIP, msg);
            ExcelReporter.writeSportsSkipped(city);
            throw new SkipException(msg);
        }

        // Screenshot 1: filter applied, genre = Sports, date chip active
        logScreenshot("FilterAppliedSS");
        ExtentReportManager.log(Status.INFO, "Filter applied: Genre = Sports, Date = This Weekend");

        TreeMap<Double, List<SportsPage.SportEvent>> byPrice = sportsPage.scrapeAndSort();

        // Screenshot 2: results visible (taken before asserting so it is always captured)
        logScreenshot("SportsResultSS");

        // Write Excel regardless of outcome so the sheet is always present in the report
        ExcelReporter.writeSportsEvents(byPrice);

        Assert.assertFalse(byPrice.isEmpty(),
                "No sports events found for the coming weekend.");

        // Assert every scraped event has a non-empty name
        for (List<SportsPage.SportEvent> bucket : byPrice.values()) {
            for (SportsPage.SportEvent e : bucket) {
                Assert.assertFalse(e.name.isBlank(),
                        "An event with a blank name was scraped.");
            }
        }

        String header  = String.format("%-48s | %-32s | %s", "Event Name", "Venue", "Price");
        String divider = "-".repeat(100);
        StringBuilder sb = new StringBuilder()
                .append("\n").append(header).append("\n").append(divider).append("\n");

        for (Map.Entry<Double, List<SportsPage.SportEvent>> entry : byPrice.entrySet()) {
            for (SportsPage.SportEvent e : entry.getValue()) {
                sb.append(e).append("\n");
            }
        }
        long total = byPrice.values().stream().mapToLong(List::size).sum();
        sb.append(divider).append("\nTotal: ").append(total).append(" event(s)");

        System.out.println(sb);
        log.info("Sports events:\n{}", sb);
        ExtentReportManager.log(Status.INFO, "<pre>" + sb.toString().replace("<", "&lt;") + "</pre>");
        ExtentReportManager.log(Status.PASS, "Found " + total + " weekend sports event(s), sorted by price.");
    }
}
