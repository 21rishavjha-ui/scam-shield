package com.cyberguard.scamshield.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Unified threat analysis result returned by all analyzer services.
 *
 * <p>Demonstrates the OOP principles of <b>Encapsulation</b> (private immutable-style
 * fields exposed via getters) and the <b>Builder Design Pattern</b> for readable,
 * validated object construction across heterogeneous threat analyzers.</p>
 */
public class AnalysisResult {

	private final int riskScore;
	private final String verdict;
	private final Map<String, Integer> radarMetrics;
	private final Map<String, Object> technicalDetails;
	private final List<String> redFlags;
	private final List<PermissionDetail> permissionBreakdown;

	private AnalysisResult(Builder builder) {
		this.riskScore = builder.riskScore;
		this.verdict = builder.verdict;
		this.radarMetrics = Collections.unmodifiableMap(new LinkedHashMap<>(builder.radarMetrics));
		this.technicalDetails = Collections.unmodifiableMap(new LinkedHashMap<>(builder.technicalDetails));
		this.redFlags = Collections.unmodifiableList(List.copyOf(builder.redFlags));
		this.permissionBreakdown = Collections.unmodifiableList(List.copyOf(builder.permissionBreakdown));
	}

	public int getRiskScore() {
		return riskScore;
	}

	public String getVerdict() {
		return verdict;
	}

	public Map<String, Integer> getRadarMetrics() {
		return radarMetrics;
	}

	public Map<String, Object> getTechnicalDetails() {
		return technicalDetails;
	}

	public List<String> getRedFlags() {
		return redFlags;
	}

	public List<PermissionDetail> getPermissionBreakdown() {
		return permissionBreakdown;
	}

	public static Builder builder() {
		return new Builder();
	}

	/**
	 * Fluent builder for constructing {@link AnalysisResult} instances.
	 */
	public static class Builder {
		private int riskScore;
		private String verdict = "UNKNOWN";
		private Map<String, Integer> radarMetrics = new LinkedHashMap<>();
		private Map<String, Object> technicalDetails = new LinkedHashMap<>();
		private List<String> redFlags = List.of();
		private List<PermissionDetail> permissionBreakdown = List.of();

		public Builder riskScore(int riskScore) {
			this.riskScore = Math.max(0, Math.min(100, riskScore));
			return this;
		}

		public Builder verdict(String verdict) {
			this.verdict = verdict;
			return this;
		}

		public Builder radarMetrics(Map<String, Integer> radarMetrics) {
			this.radarMetrics = radarMetrics != null ? radarMetrics : new LinkedHashMap<>();
			return this;
		}

		public Builder technicalDetails(Map<String, Object> technicalDetails) {
			this.technicalDetails = technicalDetails != null ? technicalDetails : new LinkedHashMap<>();
			return this;
		}

		public Builder redFlags(List<String> redFlags) {
			this.redFlags = redFlags != null ? redFlags : List.of();
			return this;
		}

		public Builder permissionBreakdown(List<PermissionDetail> permissionBreakdown) {
			this.permissionBreakdown = permissionBreakdown != null ? permissionBreakdown : List.of();
			return this;
		}

		public AnalysisResult build() {
			return new AnalysisResult(this);
		}
	}
}
