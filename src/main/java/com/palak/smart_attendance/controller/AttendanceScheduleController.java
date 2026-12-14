
package com.palak.smart_attendance.controller;

import com.palak.smart_attendance.model.AttendanceSchedule;
import com.palak.smart_attendance.service.AttendanceScheduleService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schedule")
public class AttendanceScheduleController {

    private final AttendanceScheduleService attendanceScheduleService;

    public AttendanceScheduleController(
            AttendanceScheduleService attendanceScheduleService) {
        this.attendanceScheduleService = attendanceScheduleService;
    }

    // Save employee schedule
    @PostMapping("/save")
    public ResponseEntity<?> saveSchedule(
            @RequestBody AttendanceSchedule schedule) {

        try {
            AttendanceSchedule savedSchedule =
                    attendanceScheduleService.saveSchedule(schedule);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(savedSchedule);

        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(e.getMessage());
        }
    }

    // Update or upsert employee schedule
    @PutMapping("/{employeeId}")
    public ResponseEntity<AttendanceSchedule> updateSchedule(
            @PathVariable String employeeId,
            @RequestBody AttendanceSchedule schedule) {

        return ResponseEntity.ok(attendanceScheduleService.updateSchedule(employeeId, schedule));
    }

    // List all schedules
    @GetMapping
    public ResponseEntity<List<AttendanceSchedule>> getAllSchedules() {
        return ResponseEntity.ok(attendanceScheduleService.getAllSchedules());
    }

    // Get employee schedule
    @GetMapping("/{employeeId}")
    public ResponseEntity<?> getSchedule(
            @PathVariable String employeeId) {

        try {
            AttendanceSchedule schedule =
                    attendanceScheduleService.getSchedule(employeeId);

            return ResponseEntity.ok(schedule);

        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(e.getMessage());
        }
    }
}
