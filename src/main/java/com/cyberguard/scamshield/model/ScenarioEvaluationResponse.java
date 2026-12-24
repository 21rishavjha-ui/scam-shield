package com.cyberguard.scamshield.model;

/**
 * Response DTO returned after evaluating a user's choice in a simulation scenario step.
 *
 * @param scenarioId          ID of the scenario
 * @param stepNumber          Current step number evaluated
 * @param selectedChoiceKey   Choice key selected by the user (e.g., A, B, C)
 * @param safe                Whether the selected choice represents a safe response
 * @param riskImpact          Risk delta caused by the choice (negative = safer, positive = riskier)
 * @param choiceFeedback      Specific feedback for the chosen option
 * @param educationalFeedback Deep-dive explanation of the scam's manipulation tactic
 * @param psychologicalTactic Named psychological manipulation tactic (e.g., Authority Bias)
 * @param completed           Whether this was the final step in the scenario
 * @param nextStepNumber      Next step number if not completed, otherwise null
 */
public record ScenarioEvaluationResponse(
		Long scenarioId,
		int stepNumber,
		String selectedChoiceKey,
		boolean safe,
		int riskImpact,
		String choiceFeedback,
		String educationalFeedback,
		String psychologicalTactic,
		boolean completed,
		Integer nextStepNumber
) {
}
