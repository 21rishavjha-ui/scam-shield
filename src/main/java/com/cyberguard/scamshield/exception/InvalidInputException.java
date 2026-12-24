package com.cyberguard.scamshield.exception;

/**
 * Custom unchecked exception thrown when client input fails validation or parsing
 * (e.g., invalid image bytes, malformed XML, or bad URI syntax).
 *
 * <p>Demonstrates <b>Inheritance</b> by extending {@link RuntimeException} for
 * clean separation between domain validation and HTTP error mapping.</p>
 */
public class InvalidInputException extends RuntimeException {

	public InvalidInputException(String message) {
		super(message);
	}

	public InvalidInputException(String message, Throwable cause) {
		super(message, cause);
	}
}
