package com.cyberguard.scamshield.exception;

import java.time.LocalDateTime;

/**
 * Standardized JSON error payload returned by {@code GlobalExceptionHandler}.
 *
 * @param timestamp Time the error occurred
 * @param status    HTTP status code
 * @param error     HTTP reason phrase
 * @param message   Human-readable diagnostic message
 * @param path      Request URI path
 */
public record ApiError(
		LocalDateTime timestamp,
		int status,
		String error,
		String message,
		String path
) {
}
