package com.cyberguard.scamshield.service;

import com.cyberguard.scamshield.exception.InvalidInputException;
import com.cyberguard.scamshield.exception.ResourceNotFoundException;
import com.cyberguard.scamshield.model.Scenario;
import com.cyberguard.scamshield.model.ScenarioChoice;
import com.cyberguard.scamshield.model.ScenarioEvaluationRequest;
import com.cyberguard.scamshield.model.ScenarioEvaluationResponse;
import com.cyberguard.scamshield.model.ScenarioStep;
import com.cyberguard.scamshield.repository.ScenarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Service managing interactive cyber-awareness simulation scenarios.
 */
@Service
public class SimulatorService {

	private final ScenarioRepository scenarioRepository;

	public SimulatorService(ScenarioRepository scenarioRepository) {
		this.scenarioRepository = scenarioRepository;
	}

	/**
	 * Fetches all seeded interactive scenarios with their ordered steps and choices.
	 */
	@Transactional(readOnly = true)
	public List<Scenario> getAllScenarios() {
		List<Scenario> scenarios = scenarioRepository.findAll();
		for (Scenario scenario : scenarios) {
			for (ScenarioStep step : scenario.getSteps()) {
				step.getChoices().size();
			}
		}
		return scenarios;
	}

	/**
	 * Evaluates a user's choice for a given scenario and step number.
	 */
	@Transactional(readOnly = true)
	public ScenarioEvaluationResponse evaluateStep(Long scenarioId, ScenarioEvaluationRequest request) {
		if (request == null || request.getStepNumber() == null || request.getChoiceKey() == null || request.getChoiceKey().isBlank()) {
			throw new InvalidInputException("Both stepNumber and choiceKey are required for evaluation.");
		}

		Scenario scenario = scenarioRepository.findById(scenarioId)
				.orElseThrow(() -> new ResourceNotFoundException("Scenario not found with id: " + scenarioId));

		ScenarioStep step = scenario.getSteps().stream()
				.filter(s -> s.getStepNumber() == request.getStepNumber())
				.findFirst()
				.orElseThrow(() -> new ResourceNotFoundException(
						"Step " + request.getStepNumber() + " not found in scenario " + scenarioId));

		String normalizedKey = request.getChoiceKey().trim().toUpperCase(Locale.ROOT);
		ScenarioChoice choice = step.getChoices().stream()
				.filter(c -> c.getChoiceKey().equalsIgnoreCase(normalizedKey))
				.findFirst()
				.orElseThrow(() -> new InvalidInputException(
						"Invalid choiceKey '" + request.getChoiceKey() + "' for step " + request.getStepNumber()));

		int maxStep = scenario.getSteps().stream()
				.filter(Objects::nonNull)
				.mapToInt(s -> s.getStepNumber())
				.max()
				.orElse(step.getStepNumber());

		boolean completed = step.getStepNumber() >= maxStep;
		Integer nextStepNumber = completed ? null : step.getStepNumber() + 1;

		return new ScenarioEvaluationResponse(
				scenario.getId(),
				step.getStepNumber(),
				choice.getChoiceKey(),
				choice.isSafe(),
				choice.getRiskImpact(),
				choice.getFeedback(),
				step.getEducationalFeedback(),
				step.getPsychologicalTactic(),
				completed,
				nextStepNumber
		);
	}
}
