package com.palak.smart_attendance.service;

import com.palak.smart_attendance.config.PortalProperties;
import com.palak.smart_attendance.config.SeleniumConfig;
import com.palak.smart_attendance.model.PortalAction;
import org.openqa.selenium.Alert;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoAlertPresentException;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.regex.Pattern;

@Service
public class SeleniumService {

    private static final Logger log = LoggerFactory.getLogger(SeleniumService.class);

    private static final Pattern REJECTED_ACTION_PATTERN = Pattern.compile(
            "(?i)required|please select|already|failed|error|not allowed|not available|used|denied|invalid|no break");

    private final PortalProperties portalProperties;
    private final SeleniumConfig seleniumConfig;

    public SeleniumService(
            PortalProperties portalProperties,
            SeleniumConfig seleniumConfig) {
        this.portalProperties = portalProperties;
        this.seleniumConfig = seleniumConfig;
    }

    /**
     * Opens a fresh headless browser session, logs into the configured portal,
     * executes the requested attendance action, and always closes the browser.
     */
    public String executeAction(PortalAction action) {
        return executeAction(action, null);
    }

    /**
     * @param breakTypeSelectorOverride optional selector for the portal break-type
     *                                  option (used for START_BREAK when the schedule
     *                                  defines a per-break selector). Falls back to
     *                                  the global selectors.breakTypeOption.
     */
    public String executeAction(PortalAction action, String breakTypeSelectorOverride) {
        portalProperties.validateForAction(action);

        WebDriver driver = null;
        try {
            driver = seleniumConfig.createWebDriver();
            driver.manage().timeouts().pageLoadTimeout(
                    Duration.ofSeconds(portalProperties.getPageLoadTimeoutSeconds())
            );

            WebDriverWait wait = new WebDriverWait(
                    driver,
                    Duration.ofSeconds(portalProperties.getTimeoutSeconds())
            );

            log.info("Opening attendance portal for action {}", action);
            driver.get(portalProperties.getLoginUrl());

            PortalProperties.Selectors selectors = portalProperties.getSelectors();

            if (isNonBlank(selectors.getCompanyCode()) && isNonBlank(portalProperties.getCompanyCode())) {
                WebElement companyField = wait.until(
                        ExpectedConditions.visibilityOfElementLocated(parseLocator(selectors.getCompanyCode()))
                );
                companyField.clear();
                companyField.sendKeys(portalProperties.getCompanyCode());
            }

            WebElement usernameField = wait.until(
                    ExpectedConditions.visibilityOfElementLocated(parseLocator(selectors.getUsername()))
            );
            usernameField.clear();
            usernameField.sendKeys(portalProperties.getUsername());

            WebElement passwordField = wait.until(
                    ExpectedConditions.visibilityOfElementLocated(parseLocator(selectors.getPassword()))
            );
            passwordField.clear();
            passwordField.sendKeys(portalProperties.getPassword());

            WebElement loginButton = wait.until(
                    ExpectedConditions.elementToBeClickable(parseLocator(selectors.getLoginButton()))
            );
            loginButton.click();

            if (isNonBlank(selectors.getPostLoginIndicator())) {
                wait.until(ExpectedConditions.visibilityOfElementLocated(
                        parseLocator(selectors.getPostLoginIndicator())
                ));
            }

            if (isNonBlank(selectors.getAttendanceMenuToggle())) {
                WebElement menuToggle = wait.until(
                        ExpectedConditions.elementToBeClickable(parseLocator(selectors.getAttendanceMenuToggle()))
                );
                menuToggle.click();
            }

            // The attendance action buttons live inside a Bootstrap dropdown whose
            // wrapper stays display:none. Reveal it so elements become visible and
            // native clicks (which can raise confirm dialogs) work normally.
            revealAttendanceWidget(driver);

            if (action == PortalAction.CHECK_IN
                    && isNonBlank(selectors.getWorkLocationOption())) {
                By workLocationLocator = parseLocator(selectors.getWorkLocationOption());
                wait.until(ExpectedConditions.presenceOfElementLocated(workLocationLocator));
                WebElement workLocationOption = driver.findElement(workLocationLocator);
                // The work-location radio group may be hidden via CSS; JS click
                // still selects it and fires the change handler the portal binds.
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", workLocationOption);
                log.info("Selected work location via {}", selectors.getWorkLocationOption());
            }

            if (action == PortalAction.CHECK_IN
                    && isNonBlank(selectors.getShiftSelect())
                    && isNonBlank(portalProperties.getShiftValue())) {
                WebElement shiftElement = wait.until(
                        ExpectedConditions.visibilityOfElementLocated(parseLocator(selectors.getShiftSelect()))
                );
                selectOption(shiftElement, portalProperties.getShiftValue());
            }

            if (action == PortalAction.START_BREAK) {
                String breakTypeSelector = isNonBlank(breakTypeSelectorOverride)
                        ? breakTypeSelectorOverride
                        : selectors.getBreakTypeOption();
                if (isNonBlank(breakTypeSelector)) {
                    selectBreakType(driver, wait, breakTypeSelector);
                }
            }

            By actionLocator = parseLocator(portalProperties.getSelectorForAction(action));
            WebElement actionButton = clickAction(driver, wait, actionLocator);

            handlePortalDialogs(driver);
            waitForPostActionUpdate(driver, actionButton);

            if (isNonBlank(selectors.getLogoutButton())) {
                try {
                    WebElement logoutButton = wait.until(
                            ExpectedConditions.elementToBeClickable(parseLocator(selectors.getLogoutButton()))
                    );
                    logoutButton.click();
                } catch (Exception logoutEx) {
                    log.debug("Optional logout step skipped after {}: {}", action, logoutEx.getMessage());
                }
            }

            String result = "Portal action " + action + " completed successfully";
            log.info(result);
            return result;
        } finally {
            if (driver != null) {
                try {
                    driver.quit();
                } catch (Exception quitEx) {
                    log.warn("Error closing WebDriver: {}", quitEx.getMessage());
                }
            }
        }
    }

    /**
     * Reveals the attendance widget: the action-button wrapper is stuck at
     * display:none, the buttons live inside a closed Bootstrap dropdown, and a
     * "profile incomplete" modal can intercept native clicks.
     */
    private void revealAttendanceWidget(WebDriver driver) {
        ((JavascriptExecutor) driver).executeScript(
                "var w = document.getElementById('actionButtonsWrapper');"
                        + "if (w) { w.style.display = 'flex'; }"
                        + "var menus = document.querySelectorAll('.nxl-timesheets-menu');"
                        + "for (var i = 0; i < menus.length; i++) { menus[i].style.display = 'block'; }"
                        + "var modals = document.querySelectorAll('.modal.show');"
                        + "for (var j = 0; j < modals.length; j++) {"
                        + "  modals[j].classList.remove('show'); modals[j].style.display = 'none';"
                        + "}"
                        + "var backdrops = document.querySelectorAll('.modal-backdrop');"
                        + "for (var k = 0; k < backdrops.length; k++) { backdrops[k].remove(); }"
                        + "document.body.classList.remove('modal-open');"
                        + "document.body.style.overflow = '';");
    }

    /**
     * Clicks the element natively when visible, falling back to a JavaScript
     * click when the portal keeps it hidden.
     */
    private WebElement clickAction(WebDriver driver, WebDriverWait wait, By locator) {
        try {
            WebElement visible = new WebDriverWait(driver, Duration.ofSeconds(5))
                    .until(ExpectedConditions.elementToBeClickable(locator));
            visible.click();
            return visible;
        } catch (WebDriverException notClickable) {
            WebElement element = wait.until(ExpectedConditions.presenceOfElementLocated(locator));
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
            log.info("Native click unavailable ({}); clicked via JavaScript: {}",
                    notClickable.getClass().getSimpleName(), locator);
            return element;
        }
    }

    /**
     * The portal fetches break-type radios asynchronously (triggered by a header
     * hover/click). Waits for the option, nudging the portal to load them if needed.
     */
    private void selectBreakType(WebDriver driver, WebDriverWait wait, String breakTypeSelector) {
        By locator = parseLocator(breakTypeSelector);
        try {
            new WebDriverWait(driver, Duration.ofSeconds(3))
                    .until(ExpectedConditions.presenceOfElementLocated(locator));
        } catch (TimeoutException missing) {
            log.info("Break type options not loaded yet; triggering portal refresh");
            ((JavascriptExecutor) driver).executeScript(
                    "if (window.jQuery) { jQuery('.nxl-head-link').first().trigger('mouseenter'); }");
            wait.until(ExpectedConditions.presenceOfElementLocated(locator));
        }

        try {
            new WebDriverWait(driver, Duration.ofSeconds(5))
                    .until(ExpectedConditions.elementToBeClickable(locator)).click();
        } catch (WebDriverException notClickable) {
            WebElement option = driver.findElement(locator);
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", option);
            log.info("Native click unavailable ({}); selected break type via JavaScript",
                    notClickable.getClass().getSimpleName());
        }
        log.info("Selected break type via {}", breakTypeSelector);
    }

    /**
     * The portal shows native confirm/alert dialogs after actions (e.g. the
     * check-out confirmation and success alerts). Accepts them and treats
     * rejection messages as failures.
     */
    private void handlePortalDialogs(WebDriver driver) {
        long firstWaitMs = Math.max(2000L, portalProperties.getPostActionWaitMs());
        Alert alert = waitForAlert(driver, firstWaitMs);
        if (alert == null) {
            return;
        }
        rejectIfFailed(readAndAccept(alert));

        long deadline = System.currentTimeMillis() + 3000L;
        while (System.currentTimeMillis() < deadline) {
            Alert next = waitForAlert(driver, 500L);
            if (next == null) {
                return;
            }
            rejectIfFailed(readAndAccept(next));
        }
    }

    private Alert waitForAlert(WebDriver driver, long timeoutMs) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            try {
                return driver.switchTo().alert();
            } catch (NoAlertPresentException absent) {
                try {
                    Thread.sleep(150L);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return null;
                }
            }
        }
        return null;
    }

    private String readAndAccept(Alert alert) {
        String text;
        try {
            text = alert.getText();
        } catch (Exception ex) {
            text = "";
        }
        log.info("Portal dialog: {}", text);
        try {
            alert.accept();
        } catch (Exception ex) {
            log.debug("Could not accept portal dialog: {}", ex.getMessage());
        }
        return text != null ? text : "";
    }

    private void rejectIfFailed(String dialogText) {
        if (REJECTED_ACTION_PATTERN.matcher(dialogText).find()) {
            throw new IllegalStateException("Portal rejected action: " + dialogText);
        }
    }

    private void selectOption(WebElement selectElement, String targetValue) {
        Select select = new Select(selectElement);
        String trimmed = targetValue.trim();
        try {
            select.selectByValue(trimmed);
        } catch (NoSuchElementException ex) {
            select.selectByVisibleText(trimmed);
        }
    }

    private void waitForPostActionUpdate(WebDriver driver, WebElement actionButton) {
        long waitMs = Math.max(500L, portalProperties.getPostActionWaitMs());
        try {
            new WebDriverWait(driver, Duration.ofMillis(waitMs))
                    .until(ExpectedConditions.invisibilityOf(actionButton));
        } catch (TimeoutException | StaleElementReferenceException ignored) {
            // Either the UI refreshed or the button remained visible after the request completed
        }
    }

    private static boolean isNonBlank(String value) {
        return value != null && !value.isBlank();
    }

    /**
     * Parses selector strings with optional prefix:
     * id:, name:, xpath:, css:, text:, or defaults to CSS selector.
     */
    public static By parseLocator(String selector) {
        if (selector == null || selector.isBlank()) {
            throw new IllegalArgumentException("Selector must not be blank");
        }
        String trimmed = selector.trim();
        if (trimmed.startsWith("id:")) {
            return By.id(trimmed.substring(3).trim());
        }
        if (trimmed.startsWith("name:")) {
            return By.name(trimmed.substring(5).trim());
        }
        if (trimmed.startsWith("xpath:")) {
            return By.xpath(trimmed.substring(6).trim());
        }
        if (trimmed.startsWith("css:")) {
            return By.cssSelector(trimmed.substring(4).trim());
        }
        if (trimmed.startsWith("text:")) {
            String literal = toXPathLiteral(trimmed.substring(5).trim());
            return By.xpath("//*[self::button or self::a or @role='button'][contains(normalize-space(.), " + literal + ")]");
        }
        return By.cssSelector(trimmed);
    }

    private static String toXPathLiteral(String value) {
        if (!value.contains("'")) {
            return "'" + value + "'";
        }
        if (!value.contains("\"")) {
            return "\"" + value + "\"";
        }
        String[] parts = value.split("'");
        StringBuilder sb = new StringBuilder("concat(");
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                sb.append(", \"'\", ");
            }
            sb.append("'").append(parts[i]).append("'");
        }
        sb.append(")");
        return sb.toString();
    }
}
