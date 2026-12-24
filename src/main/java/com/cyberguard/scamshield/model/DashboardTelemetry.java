package com.cyberguard.scamshield.model;

import java.util.List;
import java.util.Map;

/**
 * Aggregated live telemetry DTO returned by {@code GET /api/dashboard/telemetry}.
 */
public record DashboardTelemetry(
		long totalReports,
		long criticalAlertsCount,
		long totalUpvotes,
		long simulatedSessionsCount,
		Map<String, List<Integer>> sparklines,
		Map<String, Long> categoryDistribution,
		Map<String, Long> cityHotspots,
		List<ScamReport> latestAlerts,
		Map<String, Object> latestScanSummary
) {
}
