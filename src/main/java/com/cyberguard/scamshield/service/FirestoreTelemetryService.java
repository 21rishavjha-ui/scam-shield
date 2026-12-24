package com.cyberguard.scamshield.service;

import com.cyberguard.scamshield.model.AnalysisResult;
import com.cyberguard.scamshield.model.DashboardTelemetry;
import com.cyberguard.scamshield.model.ScamReport;
import com.cyberguard.scamshield.model.ScenarioEvaluationResponse;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;

/**
 * Service managing Firestore {@code "scan_logs"}, {@code "simulator_sessions"},
 * and live aggregated telemetry for {@code GET /api/dashboard/telemetry}.
 */
@Service
public class FirestoreTelemetryService {

	public static final String COLLECTION_SCAN_LOGS = "scan_logs";
	public static final String COLLECTION_SIMULATOR_SESSIONS = "simulator_sessions";
	private static final List<String> TRACKED_CITIES = List.of("Delhi", "Mumbai", "Bengaluru", "Hyderabad", "Kolkata");

	private final Firestore firestore;
	private final ReportService reportService;

	public FirestoreTelemetryService(Firestore firestore, ReportService reportService) {
		this.firestore = firestore;
		this.reportService = reportService;
	}

	/**
	 * Logs every threat analyzer execution to Firestore collection {@code "scan_logs"}.
	 */
	public void logScan(String scanType, AnalysisResult result) {
		if (result == null) {
			return;
		}
		Map<String, Object> doc = new LinkedHashMap<>();
		doc.put("timestamp", Instant.now().toString());
		doc.put("scanType", scanType);
		doc.put("riskScore", result.getRiskScore());
		doc.put("verdict", result.getVerdict());
		doc.put("radarMetrics", new LinkedHashMap<>(result.getRadarMetrics()));

		try {
			firestore.collection(COLLECTION_SCAN_LOGS).document().set(doc).get();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted while logging scan to Firestore", e);
		} catch (ExecutionException e) {
			throw new IllegalStateException("Failed to log scan to Firestore", e);
		}
	}

	/**
	 * Logs completed Digital Arrest Simulator evaluations to Firestore collection {@code "simulator_sessions"}.
	 */
	public void logSimulatorSession(ScenarioEvaluationResponse eval) {
		if (eval == null || !eval.completed()) {
			return;
		}
		Map<String, Object> doc = new LinkedHashMap<>();
		doc.put("scenarioId", eval.scenarioId());
		doc.put("stepNumber", eval.stepNumber());
		doc.put("choiceKey", eval.selectedChoiceKey());
		doc.put("safe", eval.safe());
		doc.put("riskImpact", eval.riskImpact());
		doc.put("psychologicalTactic", eval.psychologicalTactic());
		doc.put("completedAt", Instant.now().toString());

		try {
			firestore.collection(COLLECTION_SIMULATOR_SESSIONS).document().set(doc).get();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted while logging simulator session", e);
		} catch (ExecutionException e) {
			throw new IllegalStateException("Failed to log simulator session to Firestore", e);
		}
	}

	/**
	 * Aggregates live telemetry from {@code scam_reports}, {@code scan_logs}, and {@code simulator_sessions}.
	 */
	public DashboardTelemetry getTelemetry() {
		List<ScamReport> allReports = reportService.getReports(null);

		long totalReports = allReports.size();
		long criticalAlertsCount = allReports.stream()
				.filter(r -> "HIGH".equalsIgnoreCase(r.getSeverity()) || "CRITICAL".equalsIgnoreCase(r.getSeverity()))
				.count();
		long totalUpvotes = allReports.stream()
				.filter(Objects::nonNull)
				.mapToLong(r -> r.getUpvotes())
				.sum();

		Map<String, Long> categoryDistribution = new LinkedHashMap<>();
		Map<String, Long> cityHotspots = new LinkedHashMap<>();
		for (String city : TRACKED_CITIES) {
			cityHotspots.put(city, 0L);
		}

		for (ScamReport r : allReports) {
			String cat = r.getCategory() != null ? r.getCategory() : "OTHER";
			categoryDistribution.put(cat, categoryDistribution.getOrDefault(cat, 0L) + 1L);

			String city = r.getCity();
			if (city != null && cityHotspots.containsKey(city)) {
				cityHotspots.put(city, cityHotspots.get(city) + 1L);
			}
		}

		List<ScamReport> latestAlerts = allReports.size() > 6 ? allReports.subList(0, 6) : allReports;

		long simulatedSessionsCount = countCollection(COLLECTION_SIMULATOR_SESSIONS);
		Map<String, Object> latestScanSummary = fetchLatestScanSummary();

		Map<String, List<Integer>> sparklines = new LinkedHashMap<>();
		sparklines.put("reports", buildTrend((int) totalReports));
		sparklines.put("critical", buildTrend((int) criticalAlertsCount));
		sparklines.put("upvotes", buildTrend((int) totalUpvotes));
		sparklines.put("sessions", buildTrend((int) simulatedSessionsCount));

		return new DashboardTelemetry(
				totalReports,
				criticalAlertsCount,
				totalUpvotes,
				simulatedSessionsCount,
				sparklines,
				categoryDistribution,
				cityHotspots,
				latestAlerts,
				latestScanSummary
		);
	}

	private long countCollection(String collectionName) {
		try {
			return firestore.collection(Objects.requireNonNull(collectionName)).get().get().size();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted while counting " + collectionName, e);
		} catch (ExecutionException e) {
			throw new IllegalStateException("Failed to count " + collectionName, e);
		}
	}

	private Map<String, Object> fetchLatestScanSummary() {
		try {
			List<QueryDocumentSnapshot> docs = firestore.collection(COLLECTION_SCAN_LOGS)
					.orderBy("timestamp", Query.Direction.DESCENDING)
					.limit(1)
					.get()
					.get()
					.getDocuments();

			if (docs.isEmpty()) {
				Map<String, Object> empty = new LinkedHashMap<>();
				empty.put("riskScore", 0);
				empty.put("verdict", "NO_SCANS_YET");
				empty.put("radarMetrics", Map.of(
						"visualTampering", 0,
						"authorityImpersonation", 0,
						"urgencyCoercion", 0,
						"financialTrap", 0,
						"technicalAnomaly", 0
				));
				return empty;
			}
			return new LinkedHashMap<>(docs.get(0).getData());
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted while fetching latest scan log", e);
		} catch (ExecutionException e) {
			throw new IllegalStateException("Failed to fetch latest scan log", e);
		}
	}

	private List<Integer> buildTrend(int currentVal) {
		int base = Math.max(0, currentVal);
		List<Integer> trend = new ArrayList<>(7);
		for (int i = 6; i >= 1; i--) {
			trend.add(Math.max(0, base - i));
		}
		trend.add(base);
		return trend;
	}
}
