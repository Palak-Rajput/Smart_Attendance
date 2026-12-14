package com.palak.smart_attendance.service;

import com.palak.smart_attendance.model.Attendance;
import com.palak.smart_attendance.repository.AttendanceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    @Mock
    private AttendanceRepository attendanceRepository;

    private AttendanceService attendanceService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-14T03:30:00Z"), IST);
        attendanceService = new AttendanceService(attendanceRepository, clock);
        when(attendanceRepository.save(any(Attendance.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void checkInStartBreakEndBreakAndCheckOutRecordTimestampsInConfiguredClock() {
        LocalDate today = LocalDate.of(2026, 12, 14);
        when(attendanceRepository.findByEmployeeIdAndAttendanceDate("EMP-1", today))
                .thenReturn(Optional.empty());

        Attendance checkedIn = attendanceService.checkIn("EMP-1");
        assertEquals("CHECKED_IN", checkedIn.getStatus());
        assertEquals(today, checkedIn.getAttendanceDate());

        when(attendanceRepository.findByEmployeeIdAndAttendanceDate("EMP-1", today))
                .thenReturn(Optional.of(checkedIn));

        Attendance breakStarted = attendanceService.startBreak("EMP-1");
        assertEquals(1, breakStarted.getBreaks().size());
        assertNotNull(breakStarted.getBreaks().get(0).getBreakStartTime());

        Attendance breakEnded = attendanceService.endBreak("EMP-1");
        assertNotNull(breakEnded.getBreaks().get(0).getBreakEndTime());

        Attendance checkedOut = attendanceService.checkOut("EMP-1");
        assertEquals("CHECKED_OUT", checkedOut.getStatus());
        assertNotNull(checkedOut.getCheckOutTime());
    }
}
