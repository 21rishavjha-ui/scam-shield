package com.cyberguard.scamshield.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * JPA entity representing one of the 3 user response choices for a {@link ScenarioStep}.
 */
@Entity
@Table(name = "scenario_choices")
public class ScenarioChoice {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 10)
	private String choiceKey;

	@Column(nullable = false, length = 500)
	private String text;

	@Column(nullable = false)
	private boolean safe;

	@Column(nullable = false)
	private int riskImpact;

	@Column(nullable = false, length = 1000)
	private String feedback;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "step_id", nullable = false)
	@JsonIgnore
	private ScenarioStep step;

	public ScenarioChoice() {
	}

	public ScenarioChoice(String choiceKey, String text, boolean safe, int riskImpact, String feedback) {
		this.choiceKey = choiceKey;
		this.text = text;
		this.safe = safe;
		this.riskImpact = riskImpact;
		this.feedback = feedback;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getChoiceKey() {
		return choiceKey;
	}

	public void setChoiceKey(String choiceKey) {
		this.choiceKey = choiceKey;
	}

	public String getText() {
		return text;
	}

	public void setText(String text) {
		this.text = text;
	}

	public boolean isSafe() {
		return safe;
	}

	public void setSafe(boolean safe) {
		this.safe = safe;
	}

	public int getRiskImpact() {
		return riskImpact;
	}

	public void setRiskImpact(int riskImpact) {
		this.riskImpact = riskImpact;
	}

	public String getFeedback() {
		return feedback;
	}

	public void setFeedback(String feedback) {
		this.feedback = feedback;
	}

	public ScenarioStep getStep() {
		return step;
	}

	public void setStep(ScenarioStep step) {
		this.step = step;
	}
}
