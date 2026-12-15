package com.palak.smart_attendance.config;

import com.palak.smart_attendance.model.PortalAction;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "attendance.portal")
public class PortalProperties {

    private boolean enabled = false;
    private boolean dryRun = false;
    private String loginUrl;
    private String companyCode;
    private String username;
    private String password;
    private String shiftValue;
    private int timeoutSeconds = 20;
    private int pageLoadTimeoutSeconds = 30;
    private long postActionWaitMs = 4000;
    private boolean headless = true;
    private String chromeBinary;
    private String driverPath;
    private Selectors selectors = new Selectors();

    public void validateForAction(PortalAction action) {
        requireNonBlank(loginUrl, "attendance.portal.login-url");
        requireNonBlank(username, "attendance.portal.username");
        requireNonBlank(password, "attendance.portal.password");
        requireNonBlank(selectors.getUsername(), "attendance.portal.selectors.username");
        requireNonBlank(selectors.getPassword(), "attendance.portal.selectors.password");
        requireNonBlank(selectors.getLoginButton(), "attendance.portal.selectors.login-button");
        requireNonBlank(getSelectorForAction(action), "selector for action " + action);
    }

    public String getSelectorForAction(PortalAction action) {
        return switch (action) {
            case CHECK_IN -> selectors.getCheckInButton();
            case START_BREAK -> selectors.getStartBreakButton();
            case END_BREAK -> selectors.getEndBreakButton();
            case CHECK_OUT -> selectors.getCheckOutButton();
        };
    }

    private static void requireNonBlank(String value, String propertyName) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required configuration: " + propertyName);
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isDryRun() {
        return dryRun;
    }

    public void setDryRun(boolean dryRun) {
        this.dryRun = dryRun;
    }

    public String getLoginUrl() {
        return loginUrl;
    }

    public void setLoginUrl(String loginUrl) {
        this.loginUrl = loginUrl;
    }

    public String getCompanyCode() {
        return companyCode;
    }

    public void setCompanyCode(String companyCode) {
        this.companyCode = companyCode;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getShiftValue() {
        return shiftValue;
    }

    public void setShiftValue(String shiftValue) {
        this.shiftValue = shiftValue;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public int getPageLoadTimeoutSeconds() {
        return pageLoadTimeoutSeconds;
    }

    public void setPageLoadTimeoutSeconds(int pageLoadTimeoutSeconds) {
        this.pageLoadTimeoutSeconds = pageLoadTimeoutSeconds;
    }

    public long getPostActionWaitMs() {
        return postActionWaitMs;
    }

    public void setPostActionWaitMs(long postActionWaitMs) {
        this.postActionWaitMs = postActionWaitMs;
    }

    public boolean isHeadless() {
        return headless;
    }

    public void setHeadless(boolean headless) {
        this.headless = headless;
    }

    public String getChromeBinary() {
        return chromeBinary;
    }

    public void setChromeBinary(String chromeBinary) {
        this.chromeBinary = chromeBinary;
    }

    public String getDriverPath() {
        return driverPath;
    }

    public void setDriverPath(String driverPath) {
        this.driverPath = driverPath;
    }

    public Selectors getSelectors() {
        return selectors;
    }

    public void setSelectors(Selectors selectors) {
        this.selectors = selectors;
    }

    public static class Selectors {
        private String companyCode;
        private String username;
        private String password;
        private String loginButton;
        private String postLoginIndicator;
        private String attendanceMenuToggle;
        private String shiftSelect;
        private String breakTypeOption;
        private String workLocationOption;
        private String checkInButton;
        private String checkOutButton;
        private String startBreakButton;
        private String endBreakButton;
        private String logoutButton;

        public String getCompanyCode() {
            return companyCode;
        }

        public void setCompanyCode(String companyCode) {
            this.companyCode = companyCode;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public String getLoginButton() {
            return loginButton;
        }

        public void setLoginButton(String loginButton) {
            this.loginButton = loginButton;
        }

        public String getPostLoginIndicator() {
            return postLoginIndicator;
        }

        public void setPostLoginIndicator(String postLoginIndicator) {
            this.postLoginIndicator = postLoginIndicator;
        }

        public String getAttendanceMenuToggle() {
            return attendanceMenuToggle;
        }

        public void setAttendanceMenuToggle(String attendanceMenuToggle) {
            this.attendanceMenuToggle = attendanceMenuToggle;
        }

        public String getShiftSelect() {
            return shiftSelect;
        }

        public void setShiftSelect(String shiftSelect) {
            this.shiftSelect = shiftSelect;
        }

        public String getBreakTypeOption() {
            return breakTypeOption;
        }

        public void setBreakTypeOption(String breakTypeOption) {
            this.breakTypeOption = breakTypeOption;
        }

        public String getWorkLocationOption() {
            return workLocationOption;
        }

        public void setWorkLocationOption(String workLocationOption) {
            this.workLocationOption = workLocationOption;
        }

        public String getCheckInButton() {
            return checkInButton;
        }

        public void setCheckInButton(String checkInButton) {
            this.checkInButton = checkInButton;
        }

        public String getCheckOutButton() {
            return checkOutButton;
        }

        public void setCheckOutButton(String checkOutButton) {
            this.checkOutButton = checkOutButton;
        }

        public String getStartBreakButton() {
            return startBreakButton;
        }

        public void setStartBreakButton(String startBreakButton) {
            this.startBreakButton = startBreakButton;
        }

        public String getEndBreakButton() {
            return endBreakButton;
        }

        public void setEndBreakButton(String endBreakButton) {
            this.endBreakButton = endBreakButton;
        }

        public String getLogoutButton() {
            return logoutButton;
        }

        public void setLogoutButton(String logoutButton) {
            this.logoutButton = logoutButton;
        }
    }
}
