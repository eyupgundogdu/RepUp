package com.repup.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on @Scheduled (weekly wger sync) and @Async (first sync runs in the background). */
@Configuration
@EnableScheduling
@EnableAsync
public class SchedulingConfig {
}
