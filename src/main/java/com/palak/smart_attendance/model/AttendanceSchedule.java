
package com.palak.smart_attendance.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "attendance_schedules")
public class AttendanceSchedule {

    @Id
    private String id;

    private String employeeId;

    private List<String> workingDays;

    private LocalTime checkInTime;

    private LocalTime checkOutTime;

    private LocalTime breakStartTime;

    private int breakDurationMinutes;

    // Multiple scheduled breaks (e.g. lunch + tea). When non-empty, takes
    // precedence over the legacy single breakStartTime/breakDurationMinutes.
    private List<ScheduledBreak> breaks = new ArrayList<>();

    private boolean enabled = true;

    public AttendanceSchedule() {
    }

    public static class ScheduledBreak {

        private LocalTime startTime;

        private int durationMinutes;

        // Optional selector for the portal's break-type option, e.g.
        // css:input[name="breakType"][value="1"]. Falls back to the global
        // PORTAL_SELECTOR_BREAK_TYPE when blank.
        private String breakTypeSelector;

        public ScheduledBreak() {
        }

        public ScheduledBreak(LocalTime startTime, int durationMinutes, String breakTypeSelector) {
            this.startTime = startTime;
            this.durationMinutes = durationMinutes;
            this.breakTypeSelector = breakTypeSelector;
        }

        public LocalTime getStartTime() {
            return startTime;
        }

        public void setStartTime(LocalTime startTime) {
            this.startTime = startTime;
        }

        public int getDurationMinutes() {
            return durationMinutes;
        }

        public void setDurationMinutes(int durationMinutes) {
            this.durationMinutes = durationMinutes;
        }

        public String getBreakTypeSelector() {
            return breakTypeSelector;
        }

        public void setBreakTypeSelector(String breakTypeSelector) {
            this.breakTypeSelector = breakTypeSelector;
        }
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(String employeeId) {
        this.employeeId = employeeId;
    }

    public List<String> getWorkingDays() {
        return workingDays;
    }

    public void setWorkingDays(List<String> workingDays) {
        this.workingDays = workingDays;
    }

    public LocalTime getCheckInTime() {
        return checkInTime;
    }

    public void setCheckInTime(LocalTime checkInTime) {
        this.checkInTime = checkInTime;
    }

    public LocalTime getCheckOutTime() {
        return checkOutTime;
    }

    public void setCheckOutTime(LocalTime checkOutTime) {
        this.checkOutTime = checkOutTime;
    }

    public LocalTime getBreakStartTime() {
        return breakStartTime;
    }

    public void setBreakStartTime(LocalTime breakStartTime) {
        this.breakStartTime = breakStartTime;
    }

    public int getBreakDurationMinutes() {
        return breakDurationMinutes;
    }

    public void setBreakDurationMinutes(int breakDurationMinutes) {
        this.breakDurationMinutes = breakDurationMinutes;
    }

    public List<ScheduledBreak> getBreaks() {
        return breaks;
    }

    public void setBreaks(List<ScheduledBreak> breaks) {
        this.breaks = breaks;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
