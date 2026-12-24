package com.cyberguard.scamshield.service;

import com.cyberguard.scamshield.exception.InvalidInputException;
import com.cyberguard.scamshield.model.AnalysisResult;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Service for forensic analysis of suspected Digital Arrest / impersonation video calls.
 *
 * <p>Extends {@link AbstractThreatAnalyzer} (<b>Inheritance</b>) and combines
 * {@link BufferedImage} pixel-level forensics (aspect ratio, quadrant RGB variance,
 * center-frame edge contrast variance) with behavioral flag scoring and dialogue NLP.</p>
 */
@Service
public class VideoCallAnalyzerService extends AbstractThreatAnalyzer {

	private static final List<String> AUTHORITY_KEYWORDS = List.of(
			"cbi", "police", "ncb", "enforcement directorate", "customs", "cyber cell",
			"supreme court", "warrant", "aadhaar", "trai", "inspector", "money laundering"
	);

	private static final List<String> COERCION_KEYWORDS = List.of(
			"digital arrest", "do not disconnect", "stay on video", "arrest", "freeze",
			"confidential", "do not tell", "immediately", "30 minutes", "non-bailable"
	);

	private static final List<String> FINANCIAL_KEYWORDS = List.of(
			"rbi", "safe account", "escrow", "verification account", "transfer",
			"audit", "bail", "security deposit", "upi", "rtgs", "neft"
	);

	/**
	 * Analyzes an optional video call frame, behavioral flags, and caller dialogue.
	 *
	 * @param image           optional screenshot/frame of the video call
	 * @param behavioralFlags list of observed caller behaviors
	 * @param callerDialogue  transcript or summary of what the caller said
	 * @return structured {@link AnalysisResult}
	 */
	public AnalysisResult analyzeVideoCall(
			MultipartFile image,
			List<String> behavioralFlags,
			String callerDialogue
	) {
		int visualTampering = 0;
		int authorityImpersonation = 0;
		int urgencyCoercion = 0;
		int financialTrap = 0;
		int technicalAnomaly = 0;
		int totalRisk = 0;

		List<String> redFlags = new ArrayList<>();
		Map<String, Object> technicalDetails = new LinkedHashMap<>();

		if (image != null && !image.isEmpty()) {
			ImageForensics forensics = inspectImage(image);
			technicalDetails.put("imageAnalyzed", true);
			technicalDetails.put("resolution", forensics.width() + "x" + forensics.height());
			technicalDetails.put("aspectRatio", forensics.aspectRatio());
			technicalDetails.put("quadrantRgbVariance", forensics.quadrantVariances());
			technicalDetails.put("centerEdgeContrastVariance", forensics.centerEdgeVariance());

			if (forensics.width() < 240 || forensics.height() < 240) {
				technicalAnomaly += 25;
				totalRisk += 10;
				redFlags.add("Low-resolution video frame (" + forensics.width() + "x" + forensics.height() + "), typical of re-encoded or spoofed virtual camera feeds.");
			}
			if (forensics.aspectRatio() < 0.45 || forensics.aspectRatio() > 2.4) {
				technicalAnomaly += 20;
				totalRisk += 8;
				redFlags.add("Unusual video aspect ratio (" + forensics.aspectRatio() + ") suggesting cropped or pre-recorded overlay footage.");
			}
			if (forensics.flatQuadrantCount() >= 2) {
				visualTampering += 35;
				technicalAnomaly += 20;
				totalRisk += 15;
				redFlags.add("Low RGB variance detected across " + forensics.flatQuadrantCount() + " frame quadrants, indicating a static or looped fake backdrop.");
			}
			if (forensics.centerEdgeVariance() < 120.0) {
				visualTampering += 30;
				totalRisk += 12;
				redFlags.add("Low center-frame edge contrast variance (" + forensics.centerEdgeVariance() + "), consistent with deepfake smoothing or virtual background artifacts.");
			}
		} else {
			technicalDetails.put("imageAnalyzed", false);
		}

		if (behavioralFlags != null) {
			for (String rawFlag : behavioralFlags) {
				if (rawFlag == null || rawFlag.isBlank()) {
					continue;
				}
				String flag = rawFlag.trim().toUpperCase(Locale.ROOT);
				switch (flag) {
					case "CLAIMED_POLICE_CBI" -> {
						authorityImpersonation += 35;
						totalRisk += 18;
						redFlags.add("Caller claimed to be from Police/CBI/Law Enforcement over a video call.");
					}
					case "DEMANDED_CAMERA_ON" -> {
						urgencyCoercion += 25;
						totalRisk += 12;
						redFlags.add("Caller demanded you keep your camera on continuously to enforce psychological control.");
					}
					case "THREATENED_ARREST" -> {
						urgencyCoercion += 35;
						authorityImpersonation += 20;
						totalRisk += 20;
						redFlags.add("Caller threatened immediate arrest or 'Digital Arrest', which has no legal basis in India.");
					}
					case "ASKED_FOR_RBI_SAFE_ACCOUNT" -> {
						financialTrap += 50;
						totalRisk += 28;
						redFlags.add("Caller asked to transfer funds to an 'RBI Safe/Escrow Account'—a definitive hallmark of Digital Arrest scams.");
					}
					case "LIP_SYNC_LAG" -> {
						visualTampering += 35;
						technicalAnomaly += 30;
						totalRisk += 15;
						redFlags.add("Audio-to-lip-sync lag detected, indicating possible deepfake or pre-recorded video injection.");
					}
					default -> {
						urgencyCoercion += 12;
						totalRisk += 8;
						redFlags.add("Suspicious behavioral indicator reported: " + flag);
					}
				}
			}
		}

		if (callerDialogue != null && !callerDialogue.isBlank()) {
			String lower = callerDialogue.toLowerCase(Locale.ROOT);
			int authHits = countMatches(lower, AUTHORITY_KEYWORDS);
			int coercionHits = countMatches(lower, COERCION_KEYWORDS);
			int financeHits = countMatches(lower, FINANCIAL_KEYWORDS);

			if (authHits > 0) {
				authorityImpersonation += authHits * 15;
				totalRisk += Math.min(20, authHits * 8);
				redFlags.add("Dialogue contains " + authHits + " authority impersonation keyword(s) (e.g., CBI/Police/Warrant/Aadhaar).");
			}
			if (coercionHits > 0) {
				urgencyCoercion += coercionHits * 15;
				totalRisk += Math.min(25, coercionHits * 9);
				redFlags.add("Dialogue contains " + coercionHits + " coercion/isolation phrase(s) (e.g., Digital Arrest, do not disconnect).");
			}
			if (financeHits > 0) {
				financialTrap += financeHits * 20;
				totalRisk += Math.min(30, financeHits * 12);
				redFlags.add("Dialogue contains " + financeHits + " financial trap keyword(s) (e.g., RBI safe account, escrow, transfer).");
			}
			technicalDetails.put("dialogueKeywordsMatched", authHits + coercionHits + financeHits);
		}

		int finalScore = clamp(totalRisk);
		String verdict = resolveVerdict(finalScore);

		if (redFlags.isEmpty()) {
			redFlags.add("No significant visual, behavioral, or linguistic scam indicators detected.");
		}

		return AnalysisResult.builder()
				.riskScore(finalScore)
				.verdict(verdict)
				.radarMetrics(buildRadarMetrics(visualTampering, authorityImpersonation, urgencyCoercion, financialTrap, technicalAnomaly))
				.technicalDetails(technicalDetails)
				.redFlags(redFlags)
				.build();
	}

	private String resolveVerdict(int riskScore) {
		if (riskScore >= 65) {
			return "DIGITAL_ARREST_SCAM";
		}
		if (riskScore >= 30) {
			return "SUSPICIOUS_CALL";
		}
		return "GENUINE_CALL";
	}

	private int countMatches(String text, List<String> keywords) {
		int count = 0;
		for (String keyword : keywords) {
			if (text.contains(keyword)) {
				count++;
			}
		}
		return count;
	}

	private ImageForensics inspectImage(MultipartFile file) {
		BufferedImage img;
		try {
			img = ImageIO.read(file.getInputStream());
		} catch (IOException e) {
			throw new InvalidInputException("Failed to read uploaded image file.", e);
		}
		if (img == null) {
			throw new InvalidInputException("Uploaded file is not a valid or supported image format.");
		}

		int width = img.getWidth();
		int height = img.getHeight();
		double aspectRatio = round2((double) width / Math.max(1, height));

		int midX = width / 2;
		int midY = height / 2;

		double q1 = computeRegionRgbVariance(img, 0, 0, midX, midY);
		double q2 = computeRegionRgbVariance(img, midX, 0, width, midY);
		double q3 = computeRegionRgbVariance(img, 0, midY, midX, height);
		double q4 = computeRegionRgbVariance(img, midX, midY, width, height);

		Map<String, Double> quadrantVariances = new LinkedHashMap<>();
		quadrantVariances.put("topLeft", round2(q1));
		quadrantVariances.put("topRight", round2(q2));
		quadrantVariances.put("bottomLeft", round2(q3));
		quadrantVariances.put("bottomRight", round2(q4));

		int flatQuadrants = 0;
		for (double qVar : List.of(q1, q2, q3, q4)) {
			if (qVar < 45.0) {
				flatQuadrants++;
			}
		}

		double centerEdgeVariance = round2(computeCenterEdgeContrastVariance(img));

		return new ImageForensics(width, height, aspectRatio, quadrantVariances, flatQuadrants, centerEdgeVariance);
	}

	private double computeRegionRgbVariance(BufferedImage img, int startX, int startY, int endX, int endY) {
		int count = 0;
		double sumR = 0, sumG = 0, sumB = 0;
		double sumSqR = 0, sumSqG = 0, sumSqB = 0;

		int stepX = Math.max(1, (endX - startX) / 40);
		int stepY = Math.max(1, (endY - startY) / 40);

		for (int y = startY; y < endY; y += stepY) {
			for (int x = startX; x < endX; x += stepX) {
				int rgb = img.getRGB(x, y);
				int r = (rgb >> 16) & 0xFF;
				int g = (rgb >> 8) & 0xFF;
				int b = rgb & 0xFF;

				sumR += r;
				sumG += g;
				sumB += b;
				sumSqR += (double) r * r;
				sumSqG += (double) g * g;
				sumSqB += (double) b * b;
				count++;
			}
		}
		if (count == 0) {
			return 0.0;
		}
		double varR = (sumSqR / count) - Math.pow(sumR / count, 2);
		double varG = (sumSqG / count) - Math.pow(sumG / count, 2);
		double varB = (sumSqB / count) - Math.pow(sumB / count, 2);
		return Math.max(0.0, (varR + varG + varB) / 3.0);
	}

	private double computeCenterEdgeContrastVariance(BufferedImage img) {
		int width = img.getWidth();
		int height = img.getHeight();
		int startX = Math.max(1, width / 4);
		int endX = Math.min(width - 1, (3 * width) / 4);
		int startY = Math.max(1, height / 4);
		int endY = Math.min(height - 1, (3 * height) / 4);

		int stepX = Math.max(1, (endX - startX) / 40);
		int stepY = Math.max(1, (endY - startY) / 40);

		int count = 0;
		double sumGrad = 0;
		double sumSqGrad = 0;

		for (int y = startY; y < endY; y += stepY) {
			for (int x = startX; x < endX; x += stepX) {
				double lumCenter = luminance(img.getRGB(x, y));
				double lumRight = luminance(img.getRGB(x + 1, y));
				double lumDown = luminance(img.getRGB(x, y + 1));
				double grad = Math.abs(lumCenter - lumRight) + Math.abs(lumCenter - lumDown);
				sumGrad += grad;
				sumSqGrad += grad * grad;
				count++;
			}
		}
		if (count == 0) {
			return 0.0;
		}
		return Math.max(0.0, (sumSqGrad / count) - Math.pow(sumGrad / count, 2));
	}

	private double luminance(int rgb) {
		int r = (rgb >> 16) & 0xFF;
		int g = (rgb >> 8) & 0xFF;
		int b = rgb & 0xFF;
		return 0.299 * r + 0.587 * g + 0.114 * b;
	}

	private record ImageForensics(
			int width,
			int height,
			double aspectRatio,
			Map<String, Double> quadrantVariances,
			int flatQuadrantCount,
			double centerEdgeVariance
	) {
	}
}
