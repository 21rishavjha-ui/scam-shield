package com.cyberguard.scamshield.model;

/**
 * Value object describing a single Android permission's risk profile.
 *
 * <p>Demonstrates <b>Encapsulation</b> and <b>Immutability</b> using a Java
 * {@code record}, which automatically provides canonical constructor, accessors,
 * {@code equals}, {@code hashCode}, and {@code toString}.</p>
 *
 * @param name                    Normalized Android permission name
 * @param riskLevel               Risk classification (CRITICAL, HIGH, MEDIUM, LOW)
 * @param plainEnglishExplanation Human-readable explanation of what the permission allows
 */
public record PermissionDetail(
		String name,
		String riskLevel,
		String plainEnglishExplanation
) {
}
