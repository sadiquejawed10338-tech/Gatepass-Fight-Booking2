package com.gatepass.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    public static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    /** One clock for the whole app so "now" is always IST and tests can replace it. */
    @Bean
    public Clock clock() {
        return Clock.system(ZONE);
    }
}
