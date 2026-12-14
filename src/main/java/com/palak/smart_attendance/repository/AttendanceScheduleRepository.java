
package com.palak.smart_attendance.repository;

import com.palak.smart_attendance.model.AttendanceSchedule;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AttendanceScheduleRepository
        extends MongoRepository<AttendanceSchedule, String> {

    Optional<AttendanceSchedule> findByEmployeeId(String employeeId);
}
