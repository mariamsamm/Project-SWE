package com.eventsapp.ticket.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Lets the e-ticket email be sent in the background, so booking does not wait for the mail server. */
@Configuration
@EnableAsync
public class AsyncConfig {
}
