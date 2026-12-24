package com.cyberguard.scamshield.model;

/**
 * Domain model representing a community-submitted scam report stored in
 * Google Cloud Firestore collection {@code "scam_reports"}.
 */
public class ScamReport {

	private String id;
	private String category;
	private String indicator;
	private String description;
	private String city;
	private String severity;
	private int upvotes;
	private String createdAt;

	public ScamReport() {
	}

	public ScamReport(
			String id,
			String category,
			String indicator,
			String description,
			String city,
			String severity,
			int upvotes,
			String createdAt
	) {
		this.id = id;
		this.category = category;
		this.indicator = indicator;
		this.description = description;
		this.city = city;
		this.severity = severity;
		this.upvotes = upvotes;
		this.createdAt = createdAt;
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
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

	public int getUpvotes() {
		return upvotes;
	}

	public void setUpvotes(int upvotes) {
		this.upvotes = upvotes;
	}

	public String getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(String createdAt) {
		this.createdAt = createdAt;
	}
}
