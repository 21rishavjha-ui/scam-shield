package com.cyberguard.scamshield.model;

/**
 * Request DTO for phishing URL or SMS analysis.
 *
 * <p>Demonstrates <b>Encapsulation</b> for inbound JSON payload deserialization.</p>
 */
public class PhishingRequest {

	private String input;
	private String type;

	public PhishingRequest() {
	}

	public PhishingRequest(String input, String type) {
		this.input = input;
		this.type = type;
	}

	public String getInput() {
		return input;
	}

	public void setInput(String input) {
		this.input = input;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}
}
