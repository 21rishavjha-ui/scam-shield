package com.cyberguard.scamshield.service;

import com.cyberguard.scamshield.exception.InvalidInputException;
import com.cyberguard.scamshield.exception.ResourceNotFoundException;
import com.cyberguard.scamshield.model.CreateReportRequest;
import com.cyberguard.scamshield.model.ScamReport;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;

/**
 * Service managing community-submitted scam reports in Google Cloud Firestore
 * collection {@code "scam_reports"}.
 */
@Service
public class ReportService {

	public static final String COLLECTION_SCAM_REPORTS = "scam_reports";

	private final Firestore firestore;

	public ReportService(Firestore firestore) {
		this.firestore = firestore;
	}

	/**
	 * Fetches reports ordered by {@code createdAt} descending, optionally filtered by category.
	 */
	public List<ScamReport> getReports(String category) {
		try {
			List<QueryDocumentSnapshot> docs = firestore.collection(COLLECTION_SCAM_REPORTS)
					.orderBy("createdAt", Query.Direction.DESCENDING)
					.get()
					.get()
					.getDocuments();

			List<ScamReport> results = new ArrayList<>();
			for (QueryDocumentSnapshot doc : docs) {
				ScamReport report = mapDocument(doc);
				if (category == null || category.isBlank()
						|| category.trim().equalsIgnoreCase(report.getCategory())) {
					results.add(report);
				}
			}
			return results;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted while fetching scam reports from Firestore", e);
		} catch (ExecutionException e) {
			throw new IllegalStateException("Failed to fetch scam reports from Firestore", e);
		}
	}

	/**
	 * Persists a new community scam report to Firestore and returns the saved document.
	 */
	public ScamReport createReport(CreateReportRequest request) {
		if (request == null || isBlank(request.getCategory()) || isBlank(request.getIndicator()) || isBlank(request.getDescription())) {
			throw new InvalidInputException("category, indicator, and description are required to submit a scam report.");
		}

		String severity = isBlank(request.getSeverity())
				? "MEDIUM"
				: request.getSeverity().trim().toUpperCase(Locale.ROOT);
		String city = isBlank(request.getCity()) ? "Delhi" : request.getCity().trim();
		String createdAt = Instant.now().toString();

		DocumentReference docRef = firestore.collection(COLLECTION_SCAM_REPORTS).document();
		ScamReport report = new ScamReport(
				docRef.getId(),
				request.getCategory().trim().toUpperCase(Locale.ROOT),
				request.getIndicator().trim(),
				request.getDescription().trim(),
				city,
				severity,
				0,
				createdAt
		);

		Map<String, Object> payload = toFirestoreMap(report);
		try {
			docRef.set(Objects.requireNonNull(payload)).get();
			return report;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted while saving scam report to Firestore", e);
		} catch (ExecutionException e) {
			throw new IllegalStateException("Failed to save scam report to Firestore", e);
		}
	}

	/**
	 * Atomically increments the {@code upvotes} counter using {@link FieldValue#increment(long)}.
	 */
	public ScamReport upvoteReport(String id) {
		if (isBlank(id)) {
			throw new InvalidInputException("Report ID must not be empty.");
		}
		String trimmedId = Objects.requireNonNull(id).trim();
		DocumentReference docRef = firestore.collection(COLLECTION_SCAM_REPORTS)
				.document(Objects.requireNonNull(trimmedId));
		try {
			DocumentSnapshot snapshot = docRef.get().get();
			if (!snapshot.exists()) {
				throw new ResourceNotFoundException("Scam report not found with id: " + id);
			}
			docRef.update("upvotes", FieldValue.increment(1)).get();
			DocumentSnapshot updated = docRef.get().get();
			return mapDocument(updated);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted while upvoting scam report", e);
		} catch (ExecutionException e) {
			throw new IllegalStateException("Failed to upvote scam report in Firestore", e);
		}
	}

	public Map<String, Object> toFirestoreMap(ScamReport report) {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("id", report.getId());
		map.put("category", report.getCategory());
		map.put("indicator", report.getIndicator());
		map.put("description", report.getDescription());
		map.put("city", report.getCity());
		map.put("severity", report.getSeverity());
		map.put("upvotes", report.getUpvotes());
		map.put("createdAt", report.getCreatedAt());
		return map;
	}

	private ScamReport mapDocument(DocumentSnapshot doc) {
		Long upvotesLong = doc.getLong("upvotes");
		int upvotes = upvotesLong != null ? upvotesLong.intValue() : 0;
		return new ScamReport(
				doc.getId(),
				doc.getString("category"),
				doc.getString("indicator"),
				doc.getString("description"),
				doc.getString("city"),
				doc.getString("severity"),
				upvotes,
				doc.getString("createdAt")
		);
	}

	private boolean isBlank(String s) {
		return s == null || s.isBlank();
	}
}
