package com.palak.smart_attendance.config;

import com.palak.smart_attendance.model.PortalAction;
import com.palak.smart_attendance.repository.AttendanceScheduleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
public class StartupDiagnosticsRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupDiagnosticsRunner.class);

    private final AttendanceScheduleRepository scheduleRepository;
    private final PortalProperties portalProperties;
    private final Clock clock;
    private final boolean schedulerEnabled;

    public StartupDiagnosticsRunner(
            AttendanceScheduleRepository scheduleRepository,
            PortalProperties portalProperties,
            Clock clock,
            @Value("${attendance.scheduler.enabled:true}") boolean schedulerEnabled) {
        this.scheduleRepository = scheduleRepository;
        this.portalProperties = portalProperties;
        this.clock = clock;
        this.schedulerEnabled = schedulerEnabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        long scheduleCount = scheduleRepository.count();
        log.info(
                "Smart Attendance started | timezone={} | time={} | schedulerEnabled={} | portalEnabled={} | schedulesInDb={}",
                clock.getZone().getId(),
                LocalDateTime.now(clock),
                schedulerEnabled,
                portalProperties.isEnabled(),
                scheduleCount
        );

        if (scheduleCount == 0) {
            log.warn("No attendance schedules found in MongoDB yet. Create one via POST /api/schedule/save.");
        }

        if (portalProperties.isEnabled()) {
            for (PortalAction action : PortalAction.values()) {
                try {
                    portalProperties.validateForAction(action);
                } catch (IllegalStateException ex) {
                    log.warn("Portal automation incomplete for {}: {}", action, ex.getMessage());
                }
            }
        }
    }
}
