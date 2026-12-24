package com.cyberguard.scamshield;

import com.cyberguard.scamshield.config.DataSeeder;
import com.cyberguard.scamshield.service.FirestoreTelemetryService;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ThreatAnalysisControllerTest {

	@MockitoBean
	private FirebaseApp firebaseApp;

	@MockitoBean
	private Firestore firestore;

	@MockitoBean
	private DataSeeder dataSeeder;

	@MockitoBean
	private FirestoreTelemetryService telemetryService;

	@Autowired
	private MockMvc mockMvc;

	@Test
	void analyzeVideoCallWithImageAndFlagsReturnsDigitalArrestScam() throws Exception {
		BufferedImage img = new BufferedImage(320, 240, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = img.createGraphics();
		g.setColor(new Color(30, 40, 80));
		g.fillRect(0, 0, 320, 240);
		g.dispose();

		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		ImageIO.write(img, "png", baos);
		MockMultipartFile imagePart = new MockMultipartFile("image", "frame.png", "image/png", baos.toByteArray());

		mockMvc.perform(multipart("/api/analyze/videocall")
						.file(imagePart)
						.param("behavioralFlags", "CLAIMED_POLICE_CBI", "THREATENED_ARREST", "ASKED_FOR_RBI_SAFE_ACCOUNT")
						.param("callerDialogue", "You are under digital arrest. Transfer money to RBI safe account immediately."))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.verdict").value("DIGITAL_ARREST_SCAM"))
				.andExpect(jsonPath("$.riskScore").isNumber())
				.andExpect(jsonPath("$.radarMetrics.authorityImpersonation").isNumber())
				.andExpect(jsonPath("$.technicalDetails.imageAnalyzed").value(true))
				.andExpect(jsonPath("$.technicalDetails.resolution").value("320x240"))
				.andExpect(jsonPath("$.redFlags").isArray());
	}

	@Test
	void analyzeVideoCallWithInvalidImageReturns400() throws Exception {
		MockMultipartFile badImage = new MockMultipartFile("image", "bad.png", "image/png", "not-an-image".getBytes(StandardCharsets.UTF_8));

		mockMvc.perform(multipart("/api/analyze/videocall").file(badImage))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
	}

	@Test
	void analyzePhishingDetectsTyposquattingAndUrgency() throws Exception {
		String body = """
				{
				  "input": "URGENT: Your SBI KYC is suspended! Verify immediately at https://sbi-kyc-update.xyz/login",
				  "type": "URL_OR_SMS"
				}
				""";

		mockMvc.perform(post("/api/analyze/phishing")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.verdict").value("HIGH_RISK_PHISHING"))
				.andExpect(jsonPath("$.radarMetrics.authorityImpersonation").isNumber())
				.andExpect(jsonPath("$.redFlags").isArray());
	}

	@Test
	void analyzePhishingWithMalformedUriReturns400() throws Exception {
		String body = """
				{
				  "input": "http://bad host with spaces",
				  "type": "URL"
				}
				""";

		mockMvc.perform(post("/api/analyze/phishing")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
	}

	@Test
	void analyzeAppTextDetectsTrojanCombo() throws Exception {
		String body = """
				{
				  "permissions": "android.permission.READ_SMS, android.permission.BIND_ACCESSIBILITY_SERVICE, android.permission.SYSTEM_ALERT_WINDOW"
				}
				""";

		mockMvc.perform(post("/api/analyze/app/text")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.verdict").value("MALICIOUS_APP"))
				.andExpect(jsonPath("$.technicalDetails.trojanComboBonus").value(45))
				.andExpect(jsonPath("$.permissionBreakdown.length()").value(3));
	}

	@Test
	void analyzeAppManifestParsesXmlAndRejectsXxe() throws Exception {
		String validXml = """
				<?xml version="1.0" encoding="utf-8"?>
				<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="com.example.test">
				    <uses-permission android:name="android.permission.READ_SMS"/>
				    <uses-permission android:name="android.permission.CAMERA"/>
				</manifest>
				""";
		MockMultipartFile manifest = new MockMultipartFile("file", "AndroidManifest.xml", "application/xml", validXml.getBytes(StandardCharsets.UTF_8));

		mockMvc.perform(multipart("/api/analyze/app/manifest").file(manifest))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.permissionBreakdown.length()").value(2));

		String xxeXml = """
				<?xml version="1.0" encoding="utf-8"?>
				<!DOCTYPE foo [ <!ENTITY xxe SYSTEM "file:///etc/passwd"> ]>
				<manifest><uses-permission android:name="&xxe;"/></manifest>
				""";
		MockMultipartFile xxeManifest = new MockMultipartFile("file", "AndroidManifest.xml", "application/xml", xxeXml.getBytes(StandardCharsets.UTF_8));

		mockMvc.perform(multipart("/api/analyze/app/manifest").file(xxeManifest))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
	}
}
