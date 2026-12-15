
package com.palak.smart_attendance.service;

import com.palak.smart_attendance.model.AttendanceSchedule;
import com.palak.smart_attendance.repository.AttendanceScheduleRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class AttendanceScheduleService {

    private final AttendanceScheduleRepository attendanceScheduleRepository;

    public AttendanceScheduleService(
            AttendanceScheduleRepository attendanceScheduleRepository) {
        this.attendanceScheduleRepository = attendanceScheduleRepository;
    }

    // Save employee schedule
    public AttendanceSchedule saveSchedule(AttendanceSchedule schedule) {

        Optional<AttendanceSchedule> existingSchedule =
                attendanceScheduleRepository.findByEmployeeId(
                        schedule.getEmployeeId()
                );

        if (existingSchedule.isPresent()) {
            throw new IllegalStateException(
                    "Schedule already exists for this employee."
            );
        }

        return attendanceScheduleRepository.save(schedule);
    }

    // Update existing employee schedule (or create if missing)
    public AttendanceSchedule updateSchedule(String employeeId, AttendanceSchedule updated) {

        AttendanceSchedule schedule = attendanceScheduleRepository
                .findByEmployeeId(employeeId)
                .orElseGet(AttendanceSchedule::new);

        schedule.setEmployeeId(employeeId);
        schedule.setWorkingDays(updated.getWorkingDays());
        schedule.setCheckInTime(updated.getCheckInTime());
        schedule.setCheckOutTime(updated.getCheckOutTime());
        schedule.setBreakStartTime(updated.getBreakStartTime());
        schedule.setBreakDurationMinutes(updated.getBreakDurationMinutes());
        schedule.setBreaks(updated.getBreaks());
        schedule.setEnabled(updated.isEnabled());

        return attendanceScheduleRepository.save(schedule);
    }

    // List all schedules
    public List<AttendanceSchedule> getAllSchedules() {
        return attendanceScheduleRepository.findAll();
    }

    // Get employee schedule
    public AttendanceSchedule getSchedule(String employeeId) {

        return attendanceScheduleRepository
                .findByEmployeeId(employeeId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Schedule not found for this employee."
                        )
                );
    }
}
