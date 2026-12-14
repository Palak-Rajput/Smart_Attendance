package com.palak.smart_attendance.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class TimeConfig {

    @Bean
    public Clock applicationClock(
            @Value("${attendance.timezone:Asia/Kolkata}") String timezone) {
        ZoneId zoneId = (timezone == null || timezone.isBlank())
                ? ZoneId.systemDefault()
                : ZoneId.of(timezone.trim());
        return Clock.system(zoneId);
    }
}
