package com.cyberguard.scamshield.model;

/**
 * Request DTO for submitting a new community scam report to Firestore.
 */
public class CreateReportRequest {

	private String category;
	private String indicator;
	private String description;
	private String city;
	private String severity;

	public CreateReportRequest() {
	}

	public CreateReportRequest(String category, String indicator, String description, String city, String severity) {
		this.category = category;
		this.indicator = indicator;
		this.description = description;
		this.city = city;
		this.severity = severity;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public String getIndicator() {
		return indicator;
	}

	public void setIndicator(String indicator) {
		this.indicator = indicator;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getCity() {
		return city;
	}

	public void setCity(String city) {
		this.city = city;
	}

	public String getSeverity() {
		return severity;
	}

	public void setSeverity(String severity) {
		this.severity = severity;
	}
}
