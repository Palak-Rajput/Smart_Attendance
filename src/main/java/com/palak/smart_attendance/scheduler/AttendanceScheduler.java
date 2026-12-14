package com.palak.smart_attendance.scheduler;

import com.palak.smart_attendance.config.PortalProperties;
import com.palak.smart_attendance.model.Attendance;
import com.palak.smart_attendance.model.AttendanceSchedule;
import com.palak.smart_attendance.model.AutomationStatus;
import com.palak.smart_attendance.model.BreakRecord;
import com.palak.smart_attendance.model.PortalAction;
import com.palak.smart_attendance.repository.AttendanceRepository;
import com.palak.smart_attendance.repository.AttendanceScheduleRepository;
import com.palak.smart_attendance.repository.AutomationLogRepository;
import com.palak.smart_attendance.service.AutomationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Component
public class AttendanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(AttendanceScheduler.class);

    private final AttendanceScheduleRepository attendanceScheduleRepository;
    private final AttendanceRepository attendanceRepository;
    private final AutomationLogRepository automationLogRepository;
    private final AutomationService automationService;
    private final PortalProperties portalProperties;
    private final Clock clock;
    private final boolean schedulerEnabled;
    private final int catchUpWindowMinutes;
    private final int maxRetriesPerAction;

    public AttendanceScheduler(
            AttendanceScheduleRepository attendanceScheduleRepository,
            AttendanceRepository attendanceRepository,
            AutomationLogRepository automationLogRepository,
            AutomationService automationService,
            PortalProperties portalProperties,
            Clock clock,
            @Value("${attendance.scheduler.enabled:true}") boolean schedulerEnabled,
            @Value("${attendance.scheduler.catch-up-window-minutes:15}") int catchUpWindowMinutes,
            @Value("${attendance.scheduler.max-retries-per-action:3}") int maxRetriesPerAction) {
        this.attendanceScheduleRepository = attendanceScheduleRepository;
        this.attendanceRepository = attendanceRepository;
        this.automationLogRepository = automationLogRepository;
        this.automationService = automationService;
        this.portalProperties = portalProperties;
        this.clock = clock;
        this.schedulerEnabled = schedulerEnabled;
        this.catchUpWindowMinutes = catchUpWindowMinutes;
        this.maxRetriesPerAction = maxRetriesPerAction;
    }

    @Scheduled(fixedRateString = "${attendance.scheduler.fixed-rate-ms:60000}")
    public void checkAttendanceSchedules() {
        if (!schedulerEnabled) {
            return;
        }

        LocalDate today = LocalDate.now(clock);
        LocalDateTime nowDateTime = LocalDateTime.now(clock);
        LocalTime now = nowDateTime.toLocalTime();
        DayOfWeek todayDay = today.getDayOfWeek();

        List<AttendanceSchedule> schedules = attendanceScheduleRepository.findAll();
        log.debug("Running attendance scheduler at {} ({}), schedules={}", nowDateTime, todayDay, schedules.size());

        for (AttendanceSchedule schedule : schedules) {
            processSchedule(schedule, today, todayDay, nowDateTime, now);
        }
    }

    void processSchedule(
            AttendanceSchedule schedule,
            LocalDate today,
            DayOfWeek todayDay,
            LocalDateTime nowDateTime,
            LocalTime now) {

        if (!schedule.isEnabled() || schedule.getEmployeeId() == null || schedule.getEmployeeId().isBlank()) {
            return;
        }

        if (!isWorkingDay(schedule.getWorkingDays(), todayDay)) {
            return;
        }

        Attendance todayAttendance = attendanceRepository
                .findByEmployeeIdAndAttendanceDate(schedule.getEmployeeId(), today)
                .orElse(null);

        Optional<PortalAction> dueAction = determineDueAction(schedule, todayAttendance, today, nowDateTime, now);
        if (dueAction.isEmpty()) {
            return;
        }

        PortalAction action = dueAction.get();
        String employeeId = schedule.getEmployeeId();

        if (automationLogRepository.existsByEmployeeIdAndAttendanceDateAndActionAndStatus(
                employeeId, today, action, AutomationStatus.SUCCESS)) {
            return;
        }

        long failedCount = automationLogRepository.countByEmployeeIdAndAttendanceDateAndActionAndStatus(
                employeeId, today, action, AutomationStatus.FAILED);
        if (failedCount >= maxRetriesPerAction) {
            log.warn("Skipping {} for {} on {} after {} failed attempts", action, employeeId, today, failedCount);
            return;
        }

        if (!portalProperties.isEnabled() && !portalProperties.isDryRun()) {
            if (automationLogRepository.existsByEmployeeIdAndAttendanceDateAndActionAndStatus(
                    employeeId, today, action, AutomationStatus.SKIPPED)) {
                return;
            }
        }

        log.info("Triggering automated {} for employee {}", action, employeeId);
        automationService.executeAndRecord(employeeId, action);
    }

    public Optional<PortalAction> determineDueAction(
            AttendanceSchedule schedule,
            Attendance todayAttendance,
            LocalDate today,
            LocalDateTime nowDateTime,
            LocalTime now) {

        if (schedule.getCheckInTime() == null || schedule.getCheckOutTime() == null) {
            return Optional.empty();
        }

        if (todayAttendance == null) {
            if (isWithinWindow(today, now, schedule.getCheckInTime(), catchUpWindowMinutes)) {
                return Optional.of(PortalAction.CHECK_IN);
            }
            return Optional.empty();
        }

        if (todayAttendance.getCheckOutTime() != null) {
            return Optional.empty();
        }

        BreakRecord activeBreak = todayAttendance.getBreaks().stream()
                .filter(b -> b.getBreakEndTime() == null)
                .findFirst()
                .orElse(null);

        if (activeBreak != null) {
            int breakMinutes = Math.max(1, schedule.getBreakDurationMinutes());
            LocalDateTime expectedBreakEnd = activeBreak.getBreakStartTime().plusMinutes(breakMinutes);
            if (!nowDateTime.isBefore(expectedBreakEnd)) {
                return Optional.of(PortalAction.END_BREAK);
            }
            return Optional.empty();
        }

        if (schedule.getBreakDurationMinutes() > 0 && todayAttendance.getBreaks().isEmpty()) {
            LocalTime breakStart = resolveBreakStartTime(schedule);
            if (breakStart != null
                    && breakStart.isBefore(schedule.getCheckOutTime())
                    && isWithinWindow(today, now, breakStart, catchUpWindowMinutes)) {
                return Optional.of(PortalAction.START_BREAK);
            }
        }

        if (isWithinWindow(today, now, schedule.getCheckOutTime(), catchUpWindowMinutes)) {
            return Optional.of(PortalAction.CHECK_OUT);
        }

        return Optional.empty();
    }

    public static LocalTime resolveBreakStartTime(AttendanceSchedule schedule) {
        if (schedule.getBreakStartTime() != null) {
            return schedule.getBreakStartTime();
        }
        if (schedule.getCheckInTime() == null || schedule.getCheckOutTime() == null) {
            return null;
        }
        if (!schedule.getCheckOutTime().isAfter(schedule.getCheckInTime())) {
            return null;
        }
        Duration shiftDuration = Duration.between(schedule.getCheckInTime(), schedule.getCheckOutTime());
        return schedule.getCheckInTime().plus(shiftDuration.dividedBy(2));
    }

    public static boolean isWorkingDay(List<String> workingDays, DayOfWeek todayDay) {
        if (workingDays == null || workingDays.isEmpty()) {
            return false;
        }
        String fullName = todayDay.name();
        String shortName = fullName.substring(0, 3);
        return workingDays.stream()
                .filter(day -> day != null && !day.isBlank())
                .map(day -> day.trim().toUpperCase(Locale.ROOT))
                .anyMatch(day -> day.equals(fullName) || day.equals(shortName));
    }

    public static boolean isWithinWindow(LocalDate date, LocalTime now, LocalTime target, int windowMinutes) {
        LocalDateTime nowDt = date.atTime(now);
        LocalDateTime targetDt = date.atTime(target);
        LocalDateTime windowEnd = targetDt.plusMinutes(Math.max(1, windowMinutes));
        return !nowDt.isBefore(targetDt) && nowDt.isBefore(windowEnd);
    }
}
