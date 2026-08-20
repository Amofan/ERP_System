package com.example.erp.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class DashboardTimeConfig {
    @Bean
    Clock dashboardClock() {
        return Clock.system(ZoneId.of("Asia/Shanghai"));
    }
}
