package com.cyberguard.scamshield.service;

import com.cyberguard.scamshield.exception.InvalidInputException;
import com.cyberguard.scamshield.model.AnalysisResult;
import com.cyberguard.scamshield.model.PermissionDetail;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Service for auditing Android app permissions from pasted text or uploaded
 * {@code AndroidManifest.xml} files.
 *
 * <p>Demonstrates <b>Compile-Time Polymorphism (Method Overloading)</b> via
 * {@link #analyzeApp(String)} and {@link #analyzeApp(MultipartFile)}, and enforces
 * XXE-hardened XML parsing.</p>
 */
@Service
public class AppRiskAnalyzerService extends AbstractThreatAnalyzer {

	private static final Map<String, PermissionRule> PERMISSION_CATALOG = Map.of(
			"READ_SMS", new PermissionRule(25, "CRITICAL", "Can read all incoming SMS messages including bank OTPs and transaction alerts."),
			"RECEIVE_SMS", new PermissionRule(22, "CRITICAL", "Can silently intercept incoming SMS OTPs in real time."),
			"BIND_ACCESSIBILITY_SERVICE", new PermissionRule(30, "CRITICAL", "Can observe screen content and perform taps automatically—frequently abused by banking trojans."),
			"SYSTEM_ALERT_WINDOW", new PermissionRule(20, "HIGH", "Can draw overlays on top of banking apps to steal PINs and credentials."),
			"REQUEST_INSTALL_PACKAGES", new PermissionRule(22, "HIGH", "Can silently prompt or install additional malicious APKs."),
			"READ_CONTACTS", new PermissionRule(15, "MEDIUM", "Can harvest your entire contact list for extortion or worm propagation."),
			"CAMERA", new PermissionRule(12, "MEDIUM", "Can capture photos or video without obvious indication if abused in background."),
			"RECORD_AUDIO", new PermissionRule(15, "HIGH", "Can record microphone audio, enabling eavesdropping.")
	);

	/**
	 * Overloaded method #1: analyzes a pasted list of Android permissions.
	 *
	 * @param rawPermissionsText newline, comma, or whitespace-separated permissions
	 * @return unified {@link AnalysisResult} with itemized {@link PermissionDetail} list
	 */
	public AnalysisResult analyzeApp(String rawPermissionsText) {
		if (rawPermissionsText == null || rawPermissionsText.isBlank()) {
			throw new InvalidInputException("Permission list text must not be empty.");
		}
		String[] tokens = rawPermissionsText.split("[,\\s;]+");
		Set<String> normalized = new LinkedHashSet<>();
		for (String token : tokens) {
			String clean = normalizePermissionName(token);
			if (!clean.isEmpty()) {
				normalized.add(clean);
			}
		}
		if (normalized.isEmpty()) {
			throw new InvalidInputException("No valid permission identifiers found in input.");
		}

		Map<String, Object> techDetails = new LinkedHashMap<>();
		techDetails.put("source", "TEXT_INPUT");
		techDetails.put("permissionCount", normalized.size());
		return evaluatePermissions(normalized, techDetails);
	}

	/**
	 * Overloaded method #2: analyzes an uploaded {@code AndroidManifest.xml} file
	 * using XXE-protected {@link DocumentBuilderFactory}.
	 *
	 * @param manifestFile uploaded XML manifest
	 * @return unified {@link AnalysisResult} with itemized {@link PermissionDetail} list
	 */
	public AnalysisResult analyzeApp(MultipartFile manifestFile) {
		if (manifestFile == null || manifestFile.isEmpty()) {
			throw new InvalidInputException("Uploaded AndroidManifest.xml file is empty.");
		}

		Document doc = parseManifestSafely(manifestFile);
		NodeList nodes = doc.getElementsByTagName("uses-permission");
		Set<String> permissions = new LinkedHashSet<>();

		for (int i = 0; i < nodes.getLength(); i++) {
			if (nodes.item(i) instanceof Element element) {
				String attr = element.getAttribute("android:name");
				if (attr == null || attr.isBlank()) {
					attr = element.getAttribute("name");
				}
				String clean = normalizePermissionName(attr);
				if (!clean.isEmpty()) {
					permissions.add(clean);
				}
			}
		}

		Map<String, Object> techDetails = new LinkedHashMap<>();
		techDetails.put("source", "ANDROID_MANIFEST_XML");
		techDetails.put("fileName", manifestFile.getOriginalFilename());
		techDetails.put("permissionCount", permissions.size());
		return evaluatePermissions(permissions, techDetails);
	}

	private Document parseManifestSafely(MultipartFile manifestFile) {
		try {
			DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
			factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
			factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
			factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
			factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
			factory.setXIncludeAware(false);
			factory.setExpandEntityReferences(false);

			DocumentBuilder builder = factory.newDocumentBuilder();
			return builder.parse(manifestFile.getInputStream());
		} catch (ParserConfigurationException | SAXException | IOException e) {
			throw new InvalidInputException("Malformed or unsafe AndroidManifest.xml: " + e.getMessage(), e);
		}
	}

	private AnalysisResult evaluatePermissions(Set<String> permissions, Map<String, Object> techDetails) {
		int totalRisk = 0;
		int technicalAnomaly = 0;
		int financialTrap = 0;
		int visualTampering = 0;
		int urgencyCoercion = 0;
		int authorityImpersonation = 0;

		List<String> redFlags = new ArrayList<>();
		List<PermissionDetail> breakdown = new ArrayList<>();

		for (String perm : permissions) {
			PermissionRule rule = PERMISSION_CATALOG.get(perm);
			if (rule != null) {
				totalRisk += rule.weight();
				technicalAnomaly += rule.weight();
				if ("READ_SMS".equals(perm) || "RECEIVE_SMS".equals(perm) || "BIND_ACCESSIBILITY_SERVICE".equals(perm)) {
					financialTrap += 20;
				}
				if ("SYSTEM_ALERT_WINDOW".equals(perm)) {
					visualTampering += 30;
				}
				breakdown.add(new PermissionDetail(perm, rule.riskLevel(), rule.explanation()));
				redFlags.add("[" + rule.riskLevel() + "] " + perm + ": " + rule.explanation());
			} else {
				breakdown.add(new PermissionDetail(perm, "LOW", "Standard or non-high-risk Android permission."));
			}
		}

		// Trojan co-occurrence risk multipliers
		int comboBonus = 0;
		boolean hasSms = permissions.contains("READ_SMS") || permissions.contains("RECEIVE_SMS");
		boolean hasAccessibility = permissions.contains("BIND_ACCESSIBILITY_SERVICE");
		boolean hasOverlay = permissions.contains("SYSTEM_ALERT_WINDOW");
		boolean hasInstall = permissions.contains("REQUEST_INSTALL_PACKAGES");

		if (hasAccessibility && hasSms) {
			comboBonus += 25;
			financialTrap += 30;
			redFlags.add("TROJAN COMBO: BIND_ACCESSIBILITY_SERVICE + SMS access enables automated banking OTP theft.");
		}
		if (hasAccessibility && hasOverlay) {
			comboBonus += 20;
			visualTampering += 25;
			redFlags.add("TROJAN COMBO: BIND_ACCESSIBILITY_SERVICE + SYSTEM_ALERT_WINDOW enables screen overlay credential harvesting.");
		}
		if (hasInstall && hasSms) {
			comboBonus += 20;
			urgencyCoercion += 15;
			redFlags.add("DROPPER COMBO: REQUEST_INSTALL_PACKAGES + SMS access indicates worm/dropper behavior.");
		}
		if (permissions.contains("CAMERA") && permissions.contains("RECORD_AUDIO") && permissions.contains("READ_CONTACTS")) {
			comboBonus += 15;
			urgencyCoercion += 25;
			redFlags.add("SPYWARE COMBO: CAMERA + RECORD_AUDIO + READ_CONTACTS enables covert surveillance and extortion.");
		}

		totalRisk += comboBonus;
		techDetails.put("trojanComboBonus", comboBonus);

		int finalScore = clamp(totalRisk);
		String verdict = finalScore >= 65 ? "MALICIOUS_APP" : (finalScore >= 30 ? "SUSPICIOUS_APP" : "SAFE_APP");

		if (redFlags.isEmpty()) {
			redFlags.add("No dangerous permissions or trojan combinations detected.");
		}

		return AnalysisResult.builder()
				.riskScore(finalScore)
				.verdict(verdict)
				.radarMetrics(buildRadarMetrics(visualTampering, authorityImpersonation, urgencyCoercion, financialTrap, technicalAnomaly))
				.technicalDetails(techDetails)
				.redFlags(redFlags)
				.permissionBreakdown(breakdown)
				.build();
	}

	private String normalizePermissionName(String raw) {
		if (raw == null) {
			return "";
		}
		String trimmed = raw.trim();
		int lastDot = trimmed.lastIndexOf('.');
		String shortName = (lastDot >= 0 && lastDot < trimmed.length() - 1)
				? trimmed.substring(lastDot + 1)
				: trimmed;
		return shortName.toUpperCase(Locale.ROOT);
	}

	private record PermissionRule(int weight, String riskLevel, String explanation) {
	}
}
