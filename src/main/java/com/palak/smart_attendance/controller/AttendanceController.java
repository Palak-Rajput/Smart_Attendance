
package com.palak.smart_attendance.controller;

import com.palak.smart_attendance.model.Attendance;
import com.palak.smart_attendance.service.AttendanceService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    // Constructor injection
    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    // Check-in API
    @PostMapping("/check-in")
    public ResponseEntity<?> checkIn(
            @RequestParam String employeeId) {

        try {
            Attendance attendance =
                    attendanceService.checkIn(employeeId);

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(attendance);

        } catch (IllegalStateException exception) {

            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(exception.getMessage());
        }
    }


@PostMapping("/check-out")
public ResponseEntity<?> checkOut(
        @RequestParam String employeeId) {

    try {
        Attendance attendance =
                attendanceService.checkOut(employeeId);

        return ResponseEntity.ok(attendance);

    } catch (java.util.NoSuchElementException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());

    } catch (IllegalStateException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }
}

    // Start Break API
    @PostMapping("/start-break")
    public ResponseEntity<?> startBreak(
            @RequestParam String employeeId) {

        try {
            Attendance attendance =
                    attendanceService.startBreak(employeeId);

            return ResponseEntity.ok(attendance);

        } catch (IllegalStateException exception) {

            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(exception.getMessage());
        }
    }

    // End Break API
    @PostMapping("/end-break")
    public ResponseEntity<?> endBreak(
            @RequestParam String employeeId) {

        try {
            Attendance attendance =
                    attendanceService.endBreak(employeeId);

            return ResponseEntity.ok(attendance);

        } catch (IllegalStateException exception) {

            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(exception.getMessage());
        }
    }

    // Attendance History API
    @GetMapping("/history")
    public ResponseEntity<List<Attendance>> getAttendanceHistory(
            @RequestParam String employeeId) {

        List<Attendance> history =
                attendanceService.getAttendanceHistory(employeeId);

        return ResponseEntity.ok(history);
    }


}
