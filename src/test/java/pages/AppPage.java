package pages;

/** App-level checks that don't belong to one screen. */
public class AppPage extends BasePage {

    public String currentPackage() {
        return driver.getCurrentPackage();
    }

    public boolean hasContentOnScreen() {
        return !driver.getPageSource().isEmpty();
    }
}
