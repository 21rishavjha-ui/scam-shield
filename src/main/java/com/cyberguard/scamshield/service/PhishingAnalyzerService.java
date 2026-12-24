package com.cyberguard.scamshield.service;

import com.cyberguard.scamshield.exception.InvalidInputException;
import com.cyberguard.scamshield.model.AnalysisResult;
import com.cyberguard.scamshield.model.PhishingRequest;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service for detecting phishing URLs, smishing (SMS) lures, and brand typosquatting.
 *
 * <p>Extends {@link AbstractThreatAnalyzer} (<b>Inheritance</b>) and uses
 * {@link URI} structural inspection, punycode detection, TLD heuristics, and
 * Levenshtein-based brand similarity checks.</p>
 */
@Service
public class PhishingAnalyzerService extends AbstractThreatAnalyzer {

	private static final Pattern URL_PATTERN = Pattern.compile(
			"(?i)\\b((?:https?://)[^\\s<>\"{}|\\\\^`\\[\\]]+)"
	);

	private static final Pattern IPV4_PATTERN = Pattern.compile(
			"^\\d{1,3}(?:\\.\\d{1,3}){3}$"
	);

	private static final Set<String> SUSPICIOUS_TLDS = Set.of(
			"xyz", "top", "tk", "click", "gq", "ml", "cf", "buzz", "work", "loan"
	);

	private static final Map<String, String> PROTECTED_BRANDS = Map.of(
			"sbi", "sbi.co.in",
			"hdfc", "hdfcbank.com",
			"icici", "icicibank.com",
			"paytm", "paytm.com",
			"trai", "trai.gov.in",
			"indiapost", "indiapost.gov.in"
	);

	private static final List<String> URGENCY_PHRASES = List.of(
			"kyc", "account blocked", "suspended", "urgent", "24 hours", "verify immediately",
			"pan update", "otp", "electricity", "disconnected", "customs", "refund", "lottery"
	);

	/**
	 * Analyzes a URL or SMS payload for phishing indicators.
	 *
	 * @param request inbound {@link PhishingRequest}
	 * @return unified {@link AnalysisResult}
	 */
	public AnalysisResult analyzePhishing(PhishingRequest request) {
		if (request == null || request.getInput() == null || request.getInput().isBlank()) {
			throw new InvalidInputException("Phishing analysis input must not be empty.");
		}

		String input = request.getInput().trim();
		String type = request.getType() != null ? request.getType().trim().toUpperCase(Locale.ROOT) : "URL_OR_SMS";

		int visualTampering = 0;
		int authorityImpersonation = 0;
		int urgencyCoercion = 0;
		int financialTrap = 0;
		int technicalAnomaly = 0;
		int totalRisk = 0;

		List<String> redFlags = new ArrayList<>();
		Map<String, Object> technicalDetails = new LinkedHashMap<>();
		List<String> extractedUrls = extractUrls(input, type);
		technicalDetails.put("inputType", type);
		technicalDetails.put("extractedUrls", extractedUrls);

		for (String rawUrl : extractedUrls) {
			URI uri = parseStrictUri(rawUrl);
			String host = uri.getHost();
			if (host == null || host.isBlank()) {
				throw new InvalidInputException("Bad URI: missing host in '" + rawUrl + "'");
			}
			String lowerHost = host.toLowerCase(Locale.ROOT);
			technicalDetails.put("analyzedHost", lowerHost);

			if (IPV4_PATTERN.matcher(lowerHost).matches() || lowerHost.startsWith("[")) {
				technicalAnomaly += 40;
				totalRisk += 35;
				redFlags.add("URL uses a raw IP address host (" + lowerHost + ") instead of a registered domain.");
			}

			if (lowerHost.contains("xn--")) {
				visualTampering += 35;
				technicalAnomaly += 25;
				totalRisk += 28;
				redFlags.add("Punycode (xn--) homograph domain detected in '" + lowerHost + "', used to spoof legitimate characters.");
			}

			String[] labels = lowerHost.split("\\.");
			if (labels.length > 3) {
				technicalAnomaly += 20;
				totalRisk += 15;
				redFlags.add("Excessive subdomains (" + labels.length + " domain labels) in '" + lowerHost + "' to obscure the true root domain.");
			}

			String tld = labels[labels.length - 1];
			if (SUSPICIOUS_TLDS.contains(tld)) {
				technicalAnomaly += 25;
				totalRisk += 20;
				redFlags.add("High-abuse top-level domain '." + tld + "' detected in '" + lowerHost + "'.");
			}

			for (Map.Entry<String, String> brandEntry : PROTECTED_BRANDS.entrySet()) {
				String brand = brandEntry.getKey();
				String officialDomain = brandEntry.getValue();
				if (!lowerHost.equals(officialDomain) && !lowerHost.endsWith("." + officialDomain)) {
					if (isBrandSpoofed(lowerHost, brand)) {
						authorityImpersonation += 40;
						visualTampering += 25;
						financialTrap += 25;
						totalRisk += 35;
						redFlags.add("Potential brand typosquatting/impersonation of '" + brand.toUpperCase(Locale.ROOT)
								+ "' on unofficial domain '" + lowerHost + "' (official: " + officialDomain + ").");
					}
				}
			}
		}

		String lowerInput = input.toLowerCase(Locale.ROOT);
		int urgencyHits = 0;
		for (String phrase : URGENCY_PHRASES) {
			if (lowerInput.contains(phrase)) {
				urgencyHits++;
			}
		}
		if (urgencyHits > 0) {
			urgencyCoercion += urgencyHits * 18;
			financialTrap += urgencyHits * 12;
			totalRisk += Math.min(35, urgencyHits * 10);
			redFlags.add("Detected " + urgencyHits + " social-engineering urgency/financial lure phrase(s) (e.g., KYC, blocked, OTP, refund).");
		}

		int finalScore = clamp(totalRisk);
		String verdict = finalScore >= 65 ? "HIGH_RISK_PHISHING" : (finalScore >= 30 ? "SUSPICIOUS" : "SAFE");

		if (redFlags.isEmpty()) {
			redFlags.add("No phishing, typosquatting, or urgency indicators detected.");
		}

		return AnalysisResult.builder()
				.riskScore(finalScore)
				.verdict(verdict)
				.radarMetrics(buildRadarMetrics(visualTampering, authorityImpersonation, urgencyCoercion, financialTrap, technicalAnomaly))
				.technicalDetails(technicalDetails)
				.redFlags(redFlags)
				.build();
	}

	private List<String> extractUrls(String input, String type) {
		if ("URL".equals(type)) {
			String candidate = input.contains("://") ? input : "https://" + input;
			return List.of(candidate);
		}
		List<String> urls = new ArrayList<>();
		Matcher matcher = URL_PATTERN.matcher(input);
		while (matcher.find()) {
			urls.add(matcher.group(1));
		}
		if (urls.isEmpty() && !input.contains(" ")) {
			if (input.contains("://") || input.contains(".")) {
				urls.add(input.contains("://") ? input : "https://" + input);
			}
		}
		return urls;
	}

	private URI parseStrictUri(String rawUrl) {
		try {
			URI uri = new URI(rawUrl);
			if (uri.getScheme() == null || (!uri.getScheme().equalsIgnoreCase("http") && !uri.getScheme().equalsIgnoreCase("https"))) {
				throw new InvalidInputException("Bad URI scheme in '" + rawUrl + "'. Only http/https are supported.");
			}
			return uri;
		} catch (URISyntaxException e) {
			throw new InvalidInputException("Malformed URI syntax: " + rawUrl, e);
		}
	}

	private boolean isBrandSpoofed(String host, String brand) {
		String normalized = host
				.replace('0', 'o')
				.replace('1', 'i')
				.replace('3', 'e')
				.replace('5', 's');
		if (normalized.contains(brand)) {
			return true;
		}
		String[] tokens = normalized.split("[.-]");
		for (String token : tokens) {
			if (token.length() >= 3 && levenshteinDistance(token, brand) <= 1) {
				return true;
			}
		}
		return false;
	}

	private int levenshteinDistance(String a, String b) {
		int[][] dp = new int[a.length() + 1][b.length() + 1];
		for (int i = 0; i <= a.length(); i++) {
			dp[i][0] = i;
		}
		for (int j = 0; j <= b.length(); j++) {
			dp[0][j] = j;
		}
		for (int i = 1; i <= a.length(); i++) {
			for (int j = 1; j <= b.length(); j++) {
				int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
				dp[i][j] = Math.min(
						Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
						dp[i - 1][j - 1] + cost
				);
			}
		}
		return dp[a.length()][b.length()];
	}
}
