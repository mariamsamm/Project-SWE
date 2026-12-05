package com.eventsapp.seating;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on @Scheduled, used to free seats whose 10-minute hold ran out. */
@Configuration
@EnableScheduling
public class SeatingConfig {
}
