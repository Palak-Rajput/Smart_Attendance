package com.palak.smart_attendance.controller;

import com.palak.smart_attendance.config.PortalProperties;
import com.palak.smart_attendance.model.AutomationLog;
import com.palak.smart_attendance.model.PortalAction;
import com.palak.smart_attendance.service.AutomationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
public class AutomationController {

    private final AutomationService automationService;
    private final PortalProperties portalProperties;
    private final Clock clock;
    private final boolean schedulerEnabled;

    public AutomationController(
            AutomationService automationService,
            PortalProperties portalProperties,
            Clock clock,
            @Value("${attendance.scheduler.enabled:true}") boolean schedulerEnabled) {
        this.automationService = automationService;
        this.portalProperties = portalProperties;
        this.clock = clock;
        this.schedulerEnabled = schedulerEnabled;
    }

    @GetMapping({"/", "/api/health"})
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "timezone", clock.getZone().getId(),
                "currentTime", LocalDateTime.now(clock).toString(),
                "schedulerEnabled", schedulerEnabled,
                "portalAutomationEnabled", portalProperties.isEnabled(),
                "dryRun", portalProperties.isDryRun()
        ));
    }

    @PostMapping("/api/automation/trigger")
    public ResponseEntity<AutomationLog> triggerAction(
            @RequestParam String employeeId,
            @RequestParam PortalAction action) {
        return ResponseEntity.ok(automationService.executeAndRecord(employeeId, action));
    }

    @GetMapping("/api/automation/logs")
    public ResponseEntity<List<AutomationLog>> getLogs(@RequestParam String employeeId) {
        return ResponseEntity.ok(automationService.getLogs(employeeId));
    }
}
