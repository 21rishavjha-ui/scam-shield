package com.cyberguard.scamshield;

import com.cyberguard.scamshield.config.DataSeeder;
import com.cyberguard.scamshield.model.CreateReportRequest;
import com.cyberguard.scamshield.model.DashboardTelemetry;
import com.cyberguard.scamshield.model.ScamReport;
import com.cyberguard.scamshield.model.Scenario;
import com.cyberguard.scamshield.model.ScenarioEvaluationResponse;
import com.cyberguard.scamshield.service.FirestoreTelemetryService;
import com.cyberguard.scamshield.service.ReportService;
import com.cyberguard.scamshield.service.SimulatorService;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SimulatorAndReportControllerTest {

	@MockitoBean
	private FirebaseApp firebaseApp;

	@MockitoBean
	private Firestore firestore;

	@MockitoBean
	private DataSeeder dataSeeder;

	@MockitoBean
	private ReportService reportService;

	@MockitoBean
	private SimulatorService simulatorService;

	@MockitoBean
	private FirestoreTelemetryService telemetryService;

	@Autowired
	private MockMvc mockMvc;

	@Test
	void getScenariosAndEvaluateStep() throws Exception {
		Scenario scenario = new Scenario("Digital Arrest", "DIGITAL_ARREST", "Desc", "HARD");
		scenario.setId(1L);
		when(simulatorService.getAllScenarios()).thenReturn(List.of(scenario));

		ScenarioEvaluationResponse evalResp = new ScenarioEvaluationResponse(
				1L, 1, "B", true, -20, "Good choice", "Info", "Authority Bias", false, 2);
		when(simulatorService.evaluateStep(eq(1L), any())).thenReturn(evalResp);

		mockMvc.perform(get("/api/scenarios"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));

		String evalPayload = """
				{
				  "stepNumber": 1,
				  "choiceKey": "B"
				}
				""";

		mockMvc.perform(post("/api/scenarios/1/evaluate")
						.contentType(MediaType.APPLICATION_JSON)
						.content(evalPayload))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.safe").value(true))
				.andExpect(jsonPath("$.nextStepNumber").value(2));
	}

	@Test
	void getCreateUpvoteReportsAndDashboardTelemetry() throws Exception {
		ScamReport sample = new ScamReport(
				"doc-1", "PHISHING_SMS", "https://sbi-kyc.xyz", "Fake KYC", "Delhi", "HIGH", 10, "2026-12-24T12:00:00Z");
		when(reportService.getReports(null)).thenReturn(List.of(sample));
		when(reportService.createReport(any(CreateReportRequest.class))).thenReturn(
				new ScamReport("doc-2", "PHISHING_SMS", "https://paytm-kyc-help.top", "Fake Paytm KYC", "Mumbai", "HIGH", 0, "2026-12-24T12:05:00Z"));
		when(reportService.upvoteReport("doc-1")).thenReturn(
				new ScamReport("doc-1", "PHISHING_SMS", "https://sbi-kyc.xyz", "Fake KYC", "Delhi", "HIGH", 11, "2026-12-24T12:00:00Z"));

		DashboardTelemetry telemetry = new DashboardTelemetry(
				12, 8, 400, 5,
				Map.of("reports", List.of(6, 7, 8, 9, 10, 11, 12)),
				Map.of("DIGITAL_ARREST", 3L),
				Map.of("Delhi", 3L, "Mumbai", 3L, "Bengaluru", 2L, "Hyderabad", 2L, "Kolkata", 2L),
				List.of(sample),
				Map.of("riskScore", 85, "verdict", "HIGH_RISK_PHISHING")
		);
		when(telemetryService.getTelemetry()).thenReturn(telemetry);

		mockMvc.perform(get("/api/reports"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value("doc-1"));

		String newReport = """
				{
				  "category": "PHISHING_SMS",
				  "indicator": "https://paytm-kyc-help.top",
				  "description": "Fake Paytm KYC link asking for debit card PIN.",
				  "city": "Mumbai",
				  "severity": "HIGH"
				}
				""";

		mockMvc.perform(post("/api/reports")
						.contentType(MediaType.APPLICATION_JSON)
						.content(newReport))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value("doc-2"))
				.andExpect(jsonPath("$.city").value("Mumbai"));

		mockMvc.perform(post("/api/reports/doc-1/upvote"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.upvotes").value(11));

		mockMvc.perform(get("/api/dashboard/telemetry"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalReports").value(12))
				.andExpect(jsonPath("$.cityHotspots.Delhi").value(3));
	}
}
