package com.cyberguard.scamshield.model;

/**
 * Request DTO for evaluating a user's response in a simulation scenario step.
 */
public class ScenarioEvaluationRequest {

	private Integer stepNumber;
	private String choiceKey;

	public ScenarioEvaluationRequest() {
	}

	public ScenarioEvaluationRequest(Integer stepNumber, String choiceKey) {
		this.stepNumber = stepNumber;
		this.choiceKey = choiceKey;
	}

	public Integer getStepNumber() {
		return stepNumber;
	}

	public void setStepNumber(Integer stepNumber) {
		this.stepNumber = stepNumber;
	}

	public String getChoiceKey() {
		return choiceKey;
	}

	public void setChoiceKey(String choiceKey) {
		this.choiceKey = choiceKey;
	}
}
