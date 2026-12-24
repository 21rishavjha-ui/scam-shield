package com.cyberguard.scamshield.service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Abstract base class for all threat analysis services.
 *
 * <p>Demonstrates the OOP principles of <b>Abstraction</b> and <b>Inheritance</b>:
 * shared score normalization and 5-axis radar metric construction live here so
 * concrete analyzers ({@link VideoCallAnalyzerService}, {@link PhishingAnalyzerService},
 * {@link AppRiskAnalyzerService}) reuse consistent scoring contracts.</p>
 */
public abstract class AbstractThreatAnalyzer {

	/**
	 * Clamps a score to the inclusive range [0, 100].
	 *
	 * @param value raw score
	 * @return clamped integer in [0, 100]
	 */
	protected int clamp(int value) {
		return Math.max(0, Math.min(100, value));
	}

	/**
	 * Builds the standardized 5-dimension radar metrics map.
	 */
	protected Map<String, Integer> buildRadarMetrics(
			int visualTampering,
			int authorityImpersonation,
			int urgencyCoercion,
			int financialTrap,
			int technicalAnomaly
	) {
		Map<String, Integer> metrics = new LinkedHashMap<>();
		metrics.put("visualTampering", clamp(visualTampering));
		metrics.put("authorityImpersonation", clamp(authorityImpersonation));
		metrics.put("urgencyCoercion", clamp(urgencyCoercion));
		metrics.put("financialTrap", clamp(financialTrap));
		metrics.put("technicalAnomaly", clamp(technicalAnomaly));
		return metrics;
	}

	/**
	 * Rounds a double to 2 decimal places for clean JSON forensic metrics.
	 */
	protected double round2(double value) {
		return Math.round(value * 100.0) / 100.0;
	}
}
