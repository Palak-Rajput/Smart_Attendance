package com.palak.smart_attendance.service;

import com.palak.smart_attendance.config.PortalProperties;
import com.palak.smart_attendance.model.AttendanceSchedule;
import com.palak.smart_attendance.model.AutomationLog;
import com.palak.smart_attendance.model.AutomationStatus;
import com.palak.smart_attendance.model.PortalAction;
import com.palak.smart_attendance.repository.AutomationLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AutomationService {

    private static final Logger log = LoggerFactory.getLogger(AutomationService.class);

    private final PortalProperties portalProperties;
    private final SeleniumService seleniumService;
    private final AttendanceService attendanceService;
    private final AutomationLogRepository automationLogRepository;
    private final Clock clock;

    public AutomationService(
            PortalProperties portalProperties,
            SeleniumService seleniumService,
            AttendanceService attendanceService,
            AutomationLogRepository automationLogRepository,
            Clock clock) {
        this.portalProperties = portalProperties;
        this.seleniumService = seleniumService;
        this.attendanceService = attendanceService;
        this.automationLogRepository = automationLogRepository;
        this.clock = clock;
    }

    public AutomationLog executeAndRecord(String employeeId, PortalAction action) {
        return executeAndRecord(employeeId, action, null);
    }

    public AutomationLog executeAndRecord(
            String employeeId,
            PortalAction action,
            AttendanceSchedule.ScheduledBreak scheduledBreak) {
        long startNanos = System.nanoTime();
        LocalDate today = LocalDate.now(clock);
        LocalDateTime now = LocalDateTime.now(clock);

        if (!portalProperties.isEnabled() && !portalProperties.isDryRun()) {
            String message = "Portal automation disabled (set attendance.portal.enabled=true with login URL, credentials, and selectors).";
            return saveLog(employeeId, today, action, AutomationStatus.SKIPPED, message, now, startNanos);
        }

        try {
            String detail;
            if (portalProperties.isEnabled()) {
                String breakTypeSelector = scheduledBreak != null
                        ? scheduledBreak.getBreakTypeSelector()
                        : null;
                detail = seleniumService.executeAction(action, breakTypeSelector);
            } else {
                detail = "[DRY-RUN] Recorded local attendance without opening browser for " + action;
            }

            applyLocalAttendance(employeeId, action);
            return saveLog(employeeId, today, action, AutomationStatus.SUCCESS, detail, now, startNanos);
        } catch (Exception ex) {
            log.error("Automation failed for employee={} action={}: {}", employeeId, action, ex.getMessage(), ex);
            String message = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            return saveLog(employeeId, today, action, AutomationStatus.FAILED, message, now, startNanos);
        }
    }

    public List<AutomationLog> getLogs(String employeeId) {
        return automationLogRepository.findByEmployeeIdOrderByExecutedAtDesc(employeeId);
    }

    private void applyLocalAttendance(String employeeId, PortalAction action) {
        switch (action) {
            case CHECK_IN -> attendanceService.checkIn(employeeId);
            case START_BREAK -> attendanceService.startBreak(employeeId);
            case END_BREAK -> attendanceService.endBreak(employeeId);
            case CHECK_OUT -> attendanceService.checkOut(employeeId);
        }
    }

    private AutomationLog saveLog(
            String employeeId,
            LocalDate attendanceDate,
            PortalAction action,
            AutomationStatus status,
            String message,
            LocalDateTime executedAt,
            long startNanos) {
        long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
        AutomationLog entry = new AutomationLog(
                employeeId,
                attendanceDate,
                action,
                status,
                message,
                executedAt,
                durationMs
        );
        return automationLogRepository.save(entry);
    }
}
