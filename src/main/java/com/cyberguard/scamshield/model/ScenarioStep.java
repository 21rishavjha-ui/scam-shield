package com.cyberguard.scamshield.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/**
 * JPA entity representing a single step inside a multi-step {@link Scenario}.
 *
 * <p>Demonstrates <b>Bidirectional Association</b> and <b>Composition</b>
 * with {@link ScenarioChoice} options.</p>
 */
@Entity
@Table(name = "scenario_steps")
public class ScenarioStep {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private int stepNumber;

	@Column(nullable = false, length = 1500)
	private String dialogue;

	@Column(nullable = false, length = 500)
	private String callerBehavior;

	@Column(nullable = false, length = 1500)
	private String educationalFeedback;

	@Column(nullable = false, length = 150)
	private String psychologicalTactic;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "scenario_id", nullable = false)
	@JsonIgnore
	private Scenario scenario;

	@OneToMany(mappedBy = "step", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
	@OrderBy("choiceKey ASC")
	private List<ScenarioChoice> choices = new ArrayList<>();

	public ScenarioStep() {
	}

	public ScenarioStep(int stepNumber, String dialogue, String callerBehavior, String educationalFeedback, String psychologicalTactic) {
		this.stepNumber = stepNumber;
		this.dialogue = dialogue;
		this.callerBehavior = callerBehavior;
		this.educationalFeedback = educationalFeedback;
		this.psychologicalTactic = psychologicalTactic;
	}

	public void addChoice(ScenarioChoice choice) {
		choices.add(choice);
		choice.setStep(this);
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public int getStepNumber() {
		return stepNumber;
	}

	public void setStepNumber(int stepNumber) {
		this.stepNumber = stepNumber;
	}

	public String getDialogue() {
		return dialogue;
	}

	public void setDialogue(String dialogue) {
		this.dialogue = dialogue;
	}

	public String getCallerBehavior() {
		return callerBehavior;
	}

	public void setCallerBehavior(String callerBehavior) {
		this.callerBehavior = callerBehavior;
	}

	public String getEducationalFeedback() {
		return educationalFeedback;
	}

	public void setEducationalFeedback(String educationalFeedback) {
		this.educationalFeedback = educationalFeedback;
	}

	public String getPsychologicalTactic() {
		return psychologicalTactic;
	}

	public void setPsychologicalTactic(String psychologicalTactic) {
		this.psychologicalTactic = psychologicalTactic;
	}

	public Scenario getScenario() {
		return scenario;
	}

	public void setScenario(Scenario scenario) {
		this.scenario = scenario;
	}

	public List<ScenarioChoice> getChoices() {
		return choices;
	}

	public void setChoices(List<ScenarioChoice> choices) {
		this.choices = choices;
	}
}
