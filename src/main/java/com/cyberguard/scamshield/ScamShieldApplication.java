package com.cyberguard.scamshield;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main entry point for the CyberGuard ScamShield Spring Boot application.
 *
 * <p>Demonstrates Spring Boot's inversion of control (IoC) container bootstrap via
 * {@link SpringBootApplication}, which enables component scanning across
 * {@code com.cyberguard.scamshield.*} layered packages.</p>
 */
@SpringBootApplication
public class ScamShieldApplication {

	public static void main(String[] args) {
		SpringApplication.run(ScamShieldApplication.class, args);
	}
}
