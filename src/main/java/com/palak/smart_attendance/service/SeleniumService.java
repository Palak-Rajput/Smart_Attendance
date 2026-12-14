package com.palak.smart_attendance.service;

import com.palak.smart_attendance.config.PortalProperties;
import com.palak.smart_attendance.config.SeleniumConfig;
import com.palak.smart_attendance.model.PortalAction;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class SeleniumService {

    private static final Logger log = LoggerFactory.getLogger(SeleniumService.class);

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

            if (selectors.getPostLoginIndicator() != null && !selectors.getPostLoginIndicator().isBlank()) {
                wait.until(ExpectedConditions.visibilityOfElementLocated(
                        parseLocator(selectors.getPostLoginIndicator())
                ));
            }

            By actionLocator = parseLocator(portalProperties.getSelectorForAction(action));
            WebElement actionButton = wait.until(ExpectedConditions.elementToBeClickable(actionLocator));
            actionButton.click();

            if (selectors.getLogoutButton() != null && !selectors.getLogoutButton().isBlank()) {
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
