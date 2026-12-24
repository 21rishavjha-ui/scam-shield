package com.cyberguard.scamshield.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/**
 * JPA entity representing an interactive scam awareness simulation scenario.
 *
 * <p>Demonstrates <b>Composition (Has-A relationship)</b>: a {@link Scenario}
 * owns an ordered collection of {@link ScenarioStep} entities via cascade persistence.</p>
 */
@Entity
@Table(name = "scenarios")
public class Scenario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 150)
	private String title;

	@Column(nullable = false, length = 80)
	private String category;

	@Column(nullable = false, length = 1000)
	private String description;

	@Column(nullable = false, length = 30)
	private String difficulty;

	@OneToMany(mappedBy = "scenario", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
	@OrderBy("stepNumber ASC")
	private List<ScenarioStep> steps = new ArrayList<>();

	public Scenario() {
	}

	public Scenario(String title, String category, String description, String difficulty) {
		this.title = title;
		this.category = category;
		this.description = description;
		this.difficulty = difficulty;
	}

	public void addStep(ScenarioStep step) {
		steps.add(step);
		step.setScenario(this);
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getDifficulty() {
		return difficulty;
	}

	public void setDifficulty(String difficulty) {
		this.difficulty = difficulty;
	}

	public List<ScenarioStep> getSteps() {
		return steps;
	}

	public void setSteps(List<ScenarioStep> steps) {
		this.steps = steps;
	}
}
