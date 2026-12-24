package com.cyberguard.scamshield.controller;

import com.cyberguard.scamshield.exception.InvalidInputException;
import com.cyberguard.scamshield.model.AnalysisResult;
import com.cyberguard.scamshield.model.AppTextAnalysisRequest;
import com.cyberguard.scamshield.model.PhishingRequest;
import com.cyberguard.scamshield.service.AppRiskAnalyzerService;
import com.cyberguard.scamshield.service.FirestoreTelemetryService;
import com.cyberguard.scamshield.service.PhishingAnalyzerService;
import com.cyberguard.scamshield.service.VideoCallAnalyzerService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * REST controller exposing threat detection endpoints for video calls,
 * phishing URLs/SMS, and Android application permissions/manifests.
 *
 * <p>Logs every completed analysis to Firestore {@code "scan_logs"} via
 * {@link FirestoreTelemetryService}.</p>
 */
@RestController
@RequestMapping("/api/analyze")
public class ThreatAnalysisController {

	private final VideoCallAnalyzerService videoCallAnalyzerService;
	private final PhishingAnalyzerService phishingAnalyzerService;
	private final AppRiskAnalyzerService appRiskAnalyzerService;
	private final FirestoreTelemetryService telemetryService;

	public ThreatAnalysisController(
			VideoCallAnalyzerService videoCallAnalyzerService,
			PhishingAnalyzerService phishingAnalyzerService,
			AppRiskAnalyzerService appRiskAnalyzerService,
			FirestoreTelemetryService telemetryService
	) {
		this.videoCallAnalyzerService = videoCallAnalyzerService;
		this.phishingAnalyzerService = phishingAnalyzerService;
		this.appRiskAnalyzerService = appRiskAnalyzerService;
		this.telemetryService = telemetryService;
	}

	/**
	 * Analyzes a suspected Digital Arrest / impersonation video call.
	 */
	@PostMapping(value = "/videocall", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<AnalysisResult> analyzeVideoCall(
			@RequestParam(value = "image", required = false) MultipartFile image,
			@RequestParam(value = "behavioralFlags", required = false) List<String> behavioralFlags,
			@RequestParam(value = "callerDialogue", required = false) String callerDialogue
	) {
		AnalysisResult result = videoCallAnalyzerService.analyzeVideoCall(image, behavioralFlags, callerDialogue);
		telemetryService.logScan("VIDEO_CALL", result);
		return ResponseEntity.ok(result);
	}

	/**
	 * Analyzes a URL or SMS message for phishing, typosquatting, and urgency lures.
	 */
	@PostMapping(value = "/phishing", consumes = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<AnalysisResult> analyzePhishing(@RequestBody PhishingRequest request) {
		AnalysisResult result = phishingAnalyzerService.analyzePhishing(request);
		telemetryService.logScan("PHISHING", result);
		return ResponseEntity.ok(result);
	}

	/**
	 * Analyzes a pasted list of Android permissions (delegates to overloaded {@code analyzeApp(String)}).
	 */
	@PostMapping(value = {"/app/text", "/app"}, consumes = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<AnalysisResult> analyzeAppText(@RequestBody AppTextAnalysisRequest request) {
		if (request == null) {
			throw new InvalidInputException("Request body must not be null.");
		}
		AnalysisResult result = appRiskAnalyzerService.analyzeApp(request.getPermissions());
		telemetryService.logScan("APP_TEXT", result);
		return ResponseEntity.ok(result);
	}

	/**
	 * Analyzes an uploaded {@code AndroidManifest.xml} file (delegates to overloaded {@code analyzeApp(MultipartFile)}).
	 */
	@PostMapping(value = "/app/manifest", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<AnalysisResult> analyzeAppManifest(
			@RequestParam(value = "file", required = false) MultipartFile file,
			@RequestParam(value = "manifest", required = false) MultipartFile manifest
	) {
		MultipartFile target = (file != null && !file.isEmpty()) ? file : manifest;
		AnalysisResult result = appRiskAnalyzerService.analyzeApp(target);
		telemetryService.logScan("APP_MANIFEST", result);
		return ResponseEntity.ok(result);
	}
}
