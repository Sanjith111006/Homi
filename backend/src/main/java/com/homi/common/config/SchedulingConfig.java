package com.homi.common.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables the in-process scheduled jobs (ARCHITECTURE.md §4.5). Tests switch it off with
 * {@code homi.scheduling.enabled=false} and call the jobs directly with a fixed clock.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "homi.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}
