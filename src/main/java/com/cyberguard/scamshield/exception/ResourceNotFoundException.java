package com.cyberguard.scamshield.exception;

/**
 * Custom unchecked exception thrown when a requested entity (e.g., ScamReport or Scenario)
 * cannot be found in persistence.
 */
public class ResourceNotFoundException extends RuntimeException {

	public ResourceNotFoundException(String message) {
		super(message);
	}
}
