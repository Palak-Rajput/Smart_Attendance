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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttendanceSchedulerTest {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    @Mock
    private AttendanceScheduleRepository scheduleRepository;
    @Mock
    private AttendanceRepository attendanceRepository;
    @Mock
    private AutomationLogRepository automationLogRepository;
    @Mock
    private AutomationService automationService;

    private PortalProperties portalProperties;
    private AttendanceScheduler scheduler;
    private AttendanceSchedule schedule;

    @BeforeEach
    void setUp() {
        portalProperties = new PortalProperties();
        portalProperties.setEnabled(true);

        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-14T03:32:00Z"), IST); // 09:02 IST (Monday)
        scheduler = new AttendanceScheduler(
                scheduleRepository,
                attendanceRepository,
                automationLogRepository,
                automationService,
                portalProperties,
                fixedClock,
                true,
                15,
                3
        );

        schedule = new AttendanceSchedule();
        schedule.setEmployeeId("EMP-1");
        schedule.setWorkingDays(List.of("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"));
        schedule.setCheckInTime(LocalTime.of(9, 0));
        schedule.setBreakStartTime(LocalTime.of(13, 0));
        schedule.setBreakDurationMinutes(30);
        schedule.setCheckOutTime(LocalTime.of(18, 0));
        schedule.setEnabled(true);
    }

    @Test
    void workingDayMatchesFullAndShortNamesCaseInsensitively() {
        assertTrue(AttendanceScheduler.isWorkingDay(List.of("mon", "Tuesday"), DayOfWeek.MONDAY));
        assertTrue(AttendanceScheduler.isWorkingDay(List.of("mon", "Tuesday"), DayOfWeek.TUESDAY));
        assertFalse(AttendanceScheduler.isWorkingDay(List.of("MONDAY"), DayOfWeek.SUNDAY));
        assertFalse(AttendanceScheduler.isWorkingDay(null, DayOfWeek.MONDAY));
    }

    @Test
    void determineDueActionFollowsDailyLifecycle() {
        LocalDate today = LocalDate.of(2026, 12, 14);

        // 09:02 -> CHECK_IN
        assertEquals(
                Optional.of(PortalAction.CHECK_IN),
                scheduler.determineDueAction(schedule, null, today, today.atTime(9, 2), LocalTime.of(9, 2))
        );

        // Checked in, 13:01 -> START_BREAK
        Attendance checkedIn = new Attendance();
        checkedIn.setEmployeeId("EMP-1");
        checkedIn.setAttendanceDate(today);
        checkedIn.setCheckInTime(today.atTime(9, 2));
        assertEquals(
                Optional.of(PortalAction.START_BREAK),
                scheduler.determineDueAction(schedule, checkedIn, today, today.atTime(13, 1), LocalTime.of(13, 1))
        );

        // Active break started at 13:01, at 13:20 -> still in break
        BreakRecord br = new BreakRecord();
        br.setBreakStartTime(today.atTime(13, 1));
        checkedIn.getBreaks().add(br);
        assertEquals(
                Optional.empty(),
                scheduler.determineDueAction(schedule, checkedIn, today, today.atTime(13, 20), LocalTime.of(13, 20))
        );

        // At 13:31 -> END_BREAK
        assertEquals(
                Optional.of(PortalAction.END_BREAK),
                scheduler.determineDueAction(schedule, checkedIn, today, today.atTime(13, 31), LocalTime.of(13, 31))
        );

        // Break ended, at 18:03 -> CHECK_OUT
        br.setBreakEndTime(today.atTime(13, 31));
        assertEquals(
                Optional.of(PortalAction.CHECK_OUT),
                scheduler.determineDueAction(schedule, checkedIn, today, today.atTime(18, 3), LocalTime.of(18, 3))
        );
    }

    @Test
    void resolveBreakStartTimeFallsBackToShiftMidpoint() {
        schedule.setBreakStartTime(null);
        assertEquals(LocalTime.of(13, 30), AttendanceScheduler.resolveBreakStartTime(schedule));
    }

    @Test
    void processScheduleTriggersCheckInOnceAndRespectsMaxRetries() {
        LocalDate today = LocalDate.of(2026, 12, 14);
        LocalDateTime nowDt = today.atTime(9, 2);

        when(attendanceRepository.findByEmployeeIdAndAttendanceDate("EMP-1", today)).thenReturn(Optional.empty());
        when(automationLogRepository.existsByEmployeeIdAndAttendanceDateAndActionAndStatus(
                "EMP-1", today, PortalAction.CHECK_IN, AutomationStatus.SUCCESS)).thenReturn(false);
        when(automationLogRepository.countByEmployeeIdAndAttendanceDateAndActionAndStatus(
                "EMP-1", today, PortalAction.CHECK_IN, AutomationStatus.FAILED)).thenReturn(0L);

        scheduler.processSchedule(schedule, today, DayOfWeek.MONDAY, nowDt, LocalTime.of(9, 2));
        verify(automationService).executeAndRecord("EMP-1", PortalAction.CHECK_IN);

        // When max retries already reached, do not invoke again
        when(automationLogRepository.countByEmployeeIdAndAttendanceDateAndActionAndStatus(
                "EMP-1", today, PortalAction.CHECK_IN, AutomationStatus.FAILED)).thenReturn(3L);
        scheduler.processSchedule(schedule, today, DayOfWeek.MONDAY, nowDt, LocalTime.of(9, 3));
        verify(automationService, times(1)).executeAndRecord("EMP-1", PortalAction.CHECK_IN);
    }
}
