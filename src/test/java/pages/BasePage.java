package pages;

import driver.DriverManager;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/** Common helpers for all screens. Each app screen gets its own class that extends this one. */
public abstract class BasePage {

    protected final AndroidDriver driver = DriverManager.getDriver();

    protected WebElement waitForVisible(By locator, int seconds) {
        return new WebDriverWait(driver, Duration.ofSeconds(seconds))
                .until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected void tap(By locator) {
        waitForVisible(locator, 10).click();
    }

    protected boolean isVisible(By locator) {
        return !driver.findElements(locator).isEmpty();
    }
}
