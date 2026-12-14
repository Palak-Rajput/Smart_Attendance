
package com.palak.smart_attendance.repository;

import com.palak.smart_attendance.model.Attendance;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceRepository
        extends MongoRepository<Attendance, String> {

    // Find attendance using employee ID
    List<Attendance> findByEmployeeId(String employeeId);

    // Find attendance using date
    List<Attendance> findByAttendanceDate(LocalDate attendanceDate);

    // Find attendance for a particular employee on a particular date
    Optional<Attendance> findByEmployeeIdAndAttendanceDate(
            String employeeId,
            LocalDate attendanceDate
    );
}
