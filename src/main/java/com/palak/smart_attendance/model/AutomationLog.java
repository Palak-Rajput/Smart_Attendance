package com.palak.smart_attendance.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Document(collection = "automation_logs")
public class AutomationLog {

    @Id
    private String id;

    private String employeeId;

    private LocalDate attendanceDate;

    private PortalAction action;

    private AutomationStatus status;

    private String message;

    private LocalDateTime executedAt;

    private long durationMs;

    public AutomationLog() {
    }

    public AutomationLog(
            String employeeId,
            LocalDate attendanceDate,
            PortalAction action,
            AutomationStatus status,
            String message,
            LocalDateTime executedAt,
            long durationMs) {
        this.employeeId = employeeId;
        this.attendanceDate = attendanceDate;
        this.action = action;
        this.status = status;
        this.message = message;
        this.executedAt = executedAt;
        this.durationMs = durationMs;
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

    public LocalDate getAttendanceDate() {
        return attendanceDate;
    }

    public void setAttendanceDate(LocalDate attendanceDate) {
        this.attendanceDate = attendanceDate;
    }

    public PortalAction getAction() {
        return action;
    }

    public void setAction(PortalAction action) {
        this.action = action;
    }

    public AutomationStatus getStatus() {
        return status;
    }

    public void setStatus(AutomationStatus status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public LocalDateTime getExecutedAt() {
        return executedAt;
    }

    public void setExecutedAt(LocalDateTime executedAt) {
        this.executedAt = executedAt;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(long durationMs) {
        this.durationMs = durationMs;
    }
}
