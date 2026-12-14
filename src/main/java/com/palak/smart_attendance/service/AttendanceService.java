
package com.palak.smart_attendance.service;

import com.palak.smart_attendance.model.Attendance;
import com.palak.smart_attendance.repository.AttendanceRepository;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.palak.smart_attendance.model.BreakRecord;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final Clock clock;

    // Constructor injection
    public AttendanceService(AttendanceRepository attendanceRepository, Clock clock) {
        this.attendanceRepository = attendanceRepository;
        this.clock = clock;
    }

    // Employee check-in
    public Attendance checkIn(String employeeId) {

        LocalDate today = LocalDate.now(clock);

        // Check whether attendance already exists
        Optional<Attendance> existingAttendance =
                attendanceRepository.findByEmployeeIdAndAttendanceDate(
                        employeeId, today
                );

        if (existingAttendance.isPresent()) {
            throw new IllegalStateException(
                    "Attendance already exists for today."
            );
        }

        // Create new attendance record
        Attendance attendance = new Attendance();

        attendance.setEmployeeId(employeeId);
        attendance.setAttendanceDate(today);
        attendance.setCheckInTime(LocalDateTime.now(clock));
        attendance.setStatus("CHECKED_IN");

        // Save attendance in MongoDB
        return attendanceRepository.save(attendance);
    }


// Employee check-out
public Attendance checkOut(String employeeId) {

    LocalDate today = LocalDate.now(clock);

    // Find today's attendance
    Optional<Attendance> existingAttendance =
            attendanceRepository.findByEmployeeIdAndAttendanceDate(
                    employeeId, today
            );

    // Check whether employee has checked in
    if (existingAttendance.isEmpty()) {
        throw new java.util.NoSuchElementException(
                "No check-in record found for today."
        );
    }

    Attendance attendance = existingAttendance.get();

    // Prevent duplicate check-out
    if (attendance.getCheckOutTime() != null) {
        throw new IllegalStateException(
                "Employee has already checked out."
        );
    }

    // Update check-out details
    attendance.setCheckOutTime(LocalDateTime.now(clock));
    attendance.setStatus("CHECKED_OUT");

    // Update existing MongoDB document
    return attendanceRepository.save(attendance);
}


    // Start employee break
    public Attendance startBreak(String employeeId) {

        LocalDate today = LocalDate.now(clock);

        // Find today's attendance
        Optional<Attendance> existingAttendance =
                attendanceRepository.findByEmployeeIdAndAttendanceDate(
                        employeeId, today
                );

        if (existingAttendance.isEmpty()) {
            throw new IllegalStateException(
                    "Please check in before starting a break."
            );
        }

        Attendance attendance = existingAttendance.get();

        // Employee must not have checked out
        if (attendance.getCheckOutTime() != null) {
            throw new IllegalStateException(
                    "Cannot start a break after check-out."
            );
        }

        // Check whether another break is still active
        boolean activeBreak = attendance.getBreaks()
                .stream()
                .anyMatch(b -> b.getBreakEndTime() == null);

        if (activeBreak) {
            throw new IllegalStateException(
                    "A break is already in progress."
            );
        }

        // Create a new break record
        BreakRecord breakRecord = new BreakRecord();

        breakRecord.setBreakStartTime(LocalDateTime.now(clock));

        attendance.getBreaks().add(breakRecord);

        // Save updated attendance
        return attendanceRepository.save(attendance);
    }

    // End employee break
    public Attendance endBreak(String employeeId) {

        LocalDate today = LocalDate.now(clock);

        // Find today's attendance
        Optional<Attendance> existingAttendance =
                attendanceRepository.findByEmployeeIdAndAttendanceDate(
                        employeeId, today
                );

        if (existingAttendance.isEmpty()) {
            throw new IllegalStateException(
                    "No attendance record found for today."
            );
        }

        Attendance attendance = existingAttendance.get();

        if (attendance.getCheckOutTime() != null) {
            throw new IllegalStateException(
                    "Cannot end a break after check-out."
            );
        }

        // Find an active break
        Optional<BreakRecord> activeBreak =
                attendance.getBreaks()
                        .stream()
                        .filter(b -> b.getBreakEndTime() == null)
                        .reduce((first, second) -> second);

        if (activeBreak.isEmpty()) {
            throw new IllegalStateException(
                    "No active break found."
            );
        }

        // Record break end time
        activeBreak.get().setBreakEndTime(LocalDateTime.now(clock));

        // Save updated attendance
        return attendanceRepository.save(attendance);
    }

    // Get employee attendance history
    public List<Attendance> getAttendanceHistory(String employeeId) {

        return attendanceRepository.findByEmployeeId(employeeId);
    }


}
