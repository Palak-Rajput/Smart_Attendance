package com.palak.smart_attendance.repository;

import com.palak.smart_attendance.model.AutomationLog;
import com.palak.smart_attendance.model.AutomationStatus;
import com.palak.smart_attendance.model.PortalAction;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface AutomationLogRepository extends MongoRepository<AutomationLog, String> {

    List<AutomationLog> findByEmployeeIdOrderByExecutedAtDesc(String employeeId);

    List<AutomationLog> findByEmployeeIdAndAttendanceDate(String employeeId, LocalDate attendanceDate);

    boolean existsByEmployeeIdAndAttendanceDateAndActionAndStatus(
            String employeeId,
            LocalDate attendanceDate,
            PortalAction action,
            AutomationStatus status
    );

    long countByEmployeeIdAndAttendanceDateAndActionAndStatus(
            String employeeId,
            LocalDate attendanceDate,
            PortalAction action,
            AutomationStatus status
    );
}
