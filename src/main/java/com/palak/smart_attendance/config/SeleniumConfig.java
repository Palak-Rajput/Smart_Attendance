package com.palak.smart_attendance.config;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeDriverService;
import org.openqa.selenium.chrome.ChromeOptions;
import org.springframework.context.annotation.Configuration;

import java.io.File;

@Configuration
public class SeleniumConfig {

    private final PortalProperties portalProperties;

    public SeleniumConfig(PortalProperties portalProperties) {
        this.portalProperties = portalProperties;
    }

    public ChromeOptions buildChromeOptions() {
        ChromeOptions options = new ChromeOptions();

        if (portalProperties.isHeadless()) {
            options.addArguments("--headless=new");
        }

        // Essential flags for running Chromium reliably inside Linux containers / 24x7 servers
        options.addArguments(
                "--no-sandbox",
                "--disable-dev-shm-usage",
                "--disable-gpu",
                "--window-size=1920,1080",
                "--remote-allow-origins=*"
        );

        String chromeBinary = portalProperties.getChromeBinary();
        if (chromeBinary != null && !chromeBinary.isBlank()) {
            options.setBinary(chromeBinary.trim());
        }

        return options;
    }

    public WebDriver createWebDriver() {
        ChromeOptions options = buildChromeOptions();
        String driverPath = portalProperties.getDriverPath();

        if (driverPath != null && !driverPath.isBlank()) {
            ChromeDriverService service = new ChromeDriverService.Builder()
                    .usingDriverExecutable(new File(driverPath.trim()))
                    .build();
            return new ChromeDriver(service, options);
        }

        return new ChromeDriver(options);
    }
}
