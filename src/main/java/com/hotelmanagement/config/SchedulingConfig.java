package com.hotelmanagement.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on {@code @Scheduled} jobs (reservation hold expiry). */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
