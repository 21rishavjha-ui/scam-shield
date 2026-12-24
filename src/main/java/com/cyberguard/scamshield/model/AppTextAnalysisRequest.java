package com.cyberguard.scamshield.model;

/**
 * Request DTO for analyzing a pasted list of Android permissions.
 *
 * <p>Demonstrates <b>Encapsulation</b> for JSON payload binding.</p>
 */
public class AppTextAnalysisRequest {

	private String permissions;

	public AppTextAnalysisRequest() {
	}

	public AppTextAnalysisRequest(String permissions) {
		this.permissions = permissions;
	}

	public String getPermissions() {
		return permissions;
	}

	public void setPermissions(String permissions) {
		this.permissions = permissions;
	}
}
