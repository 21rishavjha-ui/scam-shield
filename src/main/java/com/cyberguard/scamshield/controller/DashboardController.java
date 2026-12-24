package com.cyberguard.scamshield.controller;

import com.cyberguard.scamshield.model.DashboardTelemetry;
import com.cyberguard.scamshield.service.FirestoreTelemetryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller providing live aggregated telemetry from Google Cloud Firestore
 * for the Command Overview dashboard.
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

	private final FirestoreTelemetryService telemetryService;

	public DashboardController(FirestoreTelemetryService telemetryService) {
		this.telemetryService = telemetryService;
	}

	@GetMapping("/telemetry")
	public ResponseEntity<DashboardTelemetry> getTelemetry() {
		return ResponseEntity.ok(telemetryService.getTelemetry());
	}
}
