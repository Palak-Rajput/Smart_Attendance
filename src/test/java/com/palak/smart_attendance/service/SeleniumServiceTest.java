package com.palak.smart_attendance.service;

import com.palak.smart_attendance.config.PortalProperties;
import com.palak.smart_attendance.model.PortalAction;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SeleniumServiceTest {

    @Test
    void parseLocatorSupportsPrefixesAndCssDefault() {
        assertEquals(By.id("user"), SeleniumService.parseLocator("id:user"));
        assertEquals(By.name("pwd"), SeleniumService.parseLocator("name:pwd"));
        assertEquals(By.xpath("//button[@type='submit']"), SeleniumService.parseLocator("xpath://button[@type='submit']"));
        assertEquals(By.cssSelector(".login-btn"), SeleniumService.parseLocator("css:.login-btn"));
        assertEquals(By.cssSelector("#default-css"), SeleniumService.parseLocator("#default-css"));
        assertEquals(
                By.xpath("//*[self::button or self::a or @role='button'][contains(normalize-space(.), 'Check In')]"),
                SeleniumService.parseLocator("text:Check In")
        );
    }

    @Test
    void parseLocatorRejectsBlankSelector() {
        assertThrows(IllegalArgumentException.class, () -> SeleniumService.parseLocator("  "));
    }

    @Test
    void validateForActionChecksRequiredPortalProperties() {
        PortalProperties props = new PortalProperties();
        assertThrows(IllegalStateException.class, () -> props.validateForAction(PortalAction.CHECK_IN));

        props.setLoginUrl("https://portal.example.com/login");
        props.setUsername("palak");
        props.setPassword("secret");
        props.getSelectors().setUsername("id:username");
        props.getSelectors().setPassword("id:password");
        props.getSelectors().setLoginButton("id:submit");
        props.getSelectors().setCheckInButton("text:Check In");

        props.validateForAction(PortalAction.CHECK_IN);
        assertThrows(IllegalStateException.class, () -> props.validateForAction(PortalAction.CHECK_OUT));
    }
}
