package com.cyberguard.scamshield.controller;

import com.cyberguard.scamshield.model.Scenario;
import com.cyberguard.scamshield.model.ScenarioEvaluationRequest;
import com.cyberguard.scamshield.model.ScenarioEvaluationResponse;
import com.cyberguard.scamshield.service.FirestoreTelemetryService;
import com.cyberguard.scamshield.service.SimulatorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for interactive cyber-awareness training scenarios.
 *
 * <p>Persists completed simulator sessions to Firestore {@code "simulator_sessions"}.</p>
 */
@RestController
@RequestMapping("/api/scenarios")
public class SimulatorController {

	private final SimulatorService simulatorService;
	private final FirestoreTelemetryService telemetryService;

	public SimulatorController(SimulatorService simulatorService, FirestoreTelemetryService telemetryService) {
		this.simulatorService = simulatorService;
		this.telemetryService = telemetryService;
	}

	@GetMapping
	public ResponseEntity<List<Scenario>> getScenarios() {
		return ResponseEntity.ok(simulatorService.getAllScenarios());
	}

	@PostMapping("/{id}/evaluate")
	public ResponseEntity<ScenarioEvaluationResponse> evaluateScenarioStep(
			@PathVariable Long id,
			@RequestBody ScenarioEvaluationRequest request
	) {
		ScenarioEvaluationResponse response = simulatorService.evaluateStep(id, request);
		if (response.completed()) {
			telemetryService.logSimulatorSession(response);
		}
		return ResponseEntity.ok(response);
	}
}
