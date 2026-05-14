package org.district.utils;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

/**
 * Takes screenshots and saves them in different formats.
 *
 * Every test run gets its own folder:  test-output/screenshots/Run_YYYYMMDD_HHmmss/
 * This folder is created on the first screenshot of each run.
 *
 * Three screenshot formats:
 *  - capture()        → saves a .png file to disk
 *  - captureAsBase64  → returns a Base64 string (embedded in the HTML report)
 *  - captureAsBytes   → returns raw bytes (embedded in the Cucumber HTML report)
 */
public class ScreenshotUtil {

    private static final Logger log = LogManager.getLogger(ScreenshotUtil.class);

    // Folder path for the current run — set on first screenshot, reset between runs
    private static String runFolder = null;

    private ScreenshotUtil() {}

    /**
     * Deletes all old screenshots and resets the run folder.
     * Called from SuiteListener.onStart() so each run starts clean.
     */
    public static synchronized void clearAndReset() {
        try {
            Path screenshotsRoot = Paths.get(ConfigReader.get("screenshot.dir"));
            if (Files.exists(screenshotsRoot)) {
                // Delete every file and subfolder inside the screenshots directory
                for (Path path : (Iterable<Path>) Files.walk(screenshotsRoot)::iterator) {
                    if (!path.equals(screenshotsRoot)) {
                        path.toFile().delete();
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Could not clear screenshots folder: {}", e.getMessage());
        }
        runFolder = null; // Will be recreated on the next screenshot
    }

    /**
     * Returns the folder path for this run.
     * Creates a new timestamped folder on first call.
     */
    private static synchronized String getRunFolder() {
        if (runFolder == null) {
            String timestamp = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            runFolder = ConfigReader.get("screenshot.dir") + "/Run_" + timestamp;
        }
        return runFolder;
    }

    /**
     * Saves a PNG screenshot to disk.
     * File is saved as: test-output/screenshots/Run_YYYYMMDD_HHmmss/<label>_HHmmss.png
     */
    public static String capture(WebDriver driver, String label) {
        try {
            // Create the run folder if it doesn't exist yet
            Path folder = Paths.get(getRunFolder());
            Files.createDirectories(folder);

            // Build the file name (remove special characters, add timestamp)
            String safeName  = label.replaceAll("[^A-Za-z0-9]", "_").replaceAll("_+", "_");
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HHmmss"));
            Path   destFile  = folder.resolve(safeName + "_" + timestamp + ".png");

            // Take the screenshot and copy it to the destination file
            File tempFile = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
            Files.copy(tempFile.toPath(), destFile, StandardCopyOption.REPLACE_EXISTING);

            log.info("Screenshot saved: {}", destFile);
            return destFile.toAbsolutePath().toString();
        } catch (Exception e) {
            log.error("Screenshot failed: {}", e.getMessage());
            return "";
        }
    }

    /**
     * Returns the screenshot as a Base64 string.
     * Used to embed screenshots directly in the Extent HTML report (no file path needed).
     */
    public static String captureAsBase64(WebDriver driver) {
        try {
            byte[] imageBytes = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            return Base64.getEncoder().encodeToString(imageBytes);
        } catch (Exception e) {
            log.error("Screenshot (base64) failed: {}", e.getMessage());
            return "";
        }
    }

    /**
     * Returns the screenshot as raw bytes.
     * Used by Cucumber to embed screenshots in the cucumber-report.html.
     */
    public static byte[] captureAsBytes(WebDriver driver) {
        try {
            return ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
        } catch (Exception e) {
            log.error("Screenshot (bytes) failed: {}", e.getMessage());
            return new byte[0];
        }
    }
}
