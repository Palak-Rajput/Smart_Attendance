
package com.palak.smart_attendance.model;

import java.time.LocalDateTime;

public class BreakRecord {

    private LocalDateTime breakStartTime;

    private LocalDateTime breakEndTime;

    public BreakRecord() {
    }

    public LocalDateTime getBreakStartTime() {
        return breakStartTime;
    }

    public void setBreakStartTime(LocalDateTime breakStartTime) {
        this.breakStartTime = breakStartTime;
    }

    public LocalDateTime getBreakEndTime() {
        return breakEndTime;
    }

    public void setBreakEndTime(LocalDateTime breakEndTime) {
        this.breakEndTime = breakEndTime;
    }
}
