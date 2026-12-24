package com.cyberguard.scamshield.controller;

import com.cyberguard.scamshield.model.CreateReportRequest;
import com.cyberguard.scamshield.model.ScamReport;
import com.cyberguard.scamshield.service.ReportService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for community-submitted scam reports backed by Google Cloud Firestore.
 */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

	private final ReportService reportService;

	public ReportController(ReportService reportService) {
		this.reportService = reportService;
	}

	@GetMapping
	public ResponseEntity<List<ScamReport>> getReports(
			@RequestParam(value = "category", required = false) String category
	) {
		return ResponseEntity.ok(reportService.getReports(category));
	}

	@PostMapping
	public ResponseEntity<ScamReport> createReport(@RequestBody CreateReportRequest request) {
		ScamReport created = reportService.createReport(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(created);
	}

	@PostMapping("/{id}/upvote")
	public ResponseEntity<ScamReport> upvoteReport(@PathVariable String id) {
		return ResponseEntity.ok(reportService.upvoteReport(id));
	}
}
