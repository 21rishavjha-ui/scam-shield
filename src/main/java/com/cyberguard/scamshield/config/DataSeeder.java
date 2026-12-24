package com.cyberguard.scamshield.config;

import com.cyberguard.scamshield.model.ScamReport;
import com.cyberguard.scamshield.model.Scenario;
import com.cyberguard.scamshield.model.ScenarioChoice;
import com.cyberguard.scamshield.model.ScenarioStep;
import com.cyberguard.scamshield.repository.ScenarioRepository;
import com.cyberguard.scamshield.service.ReportService;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;

/**
 * Startup data seeder implementing {@link CommandLineRunner}.
 *
 * <p>Checks Firestore {@code "scam_reports"} on startup and seeds 12 realistic
 * Indian scam reports across Delhi, Mumbai, Bengaluru, Hyderabad, and Kolkata
 * only when the collection is empty, plus seeds the 3 interactive scenarios.</p>
 */
@Component
public class DataSeeder implements CommandLineRunner {

	private final Firestore firestore;
	private final ReportService reportService;
	private final ScenarioRepository scenarioRepository;

	public DataSeeder(Firestore firestore, ReportService reportService, ScenarioRepository scenarioRepository) {
		this.firestore = firestore;
		this.reportService = reportService;
		this.scenarioRepository = scenarioRepository;
	}

	@Override
	public void run(String... args) {
		seedFirestoreReports();
		seedScenarios();
	}

	private void seedFirestoreReports() {
		try {
			boolean empty = firestore.collection(ReportService.COLLECTION_SCAM_REPORTS)
					.limit(1)
					.get()
					.get()
					.isEmpty();
			if (!empty) {
				return;
			}

			Instant now = Instant.now();
			List<ScamReport> seedList = List.of(
					new ScamReport(null, "DIGITAL_ARREST", "+91-98204-11209", "Caller posed as Mumbai Crime Branch inspector on WhatsApp video with fake police station backdrop, threatening arrest over Aadhaar.", "Mumbai", "HIGH", 47, now.minus(1, ChronoUnit.HOURS).toString()),
					new ScamReport(null, "PHISHING_SMS", "https://sbi-kyc-verify.xyz/login", "SMS claimed SBI YONO account would be blocked in 24 hours unless PAN and OTP were updated via shortened link.", "Delhi", "HIGH", 39, now.minus(3, ChronoUnit.HOURS).toString()),
					new ScamReport(null, "UPI_SCAM", "refund-support@okaxis", "Scammer sent a ₹4,999 UPI Collect request disguised as an e-commerce cashback refund.", "Bengaluru", "HIGH", 34, now.minus(6, ChronoUnit.HOURS).toString()),
					new ScamReport(null, "COURIER_PARCEL", "+91-81002-77341", "Automated IVR claiming a FedEx parcel to Bangkok with illegal passports was seized by Customs.", "Delhi", "HIGH", 52, now.minus(10, ChronoUnit.HOURS).toString()),
					new ScamReport(null, "MALICIOUS_APK", "RTO-eChallan-Update.apk", "WhatsApp message urging installation of fake RTO Challan APK requesting READ_SMS and BIND_ACCESSIBILITY_SERVICE.", "Hyderabad", "HIGH", 61, now.minus(16, ChronoUnit.HOURS).toString()),
					new ScamReport(null, "PHISHING_URL", "https://indiapost-track.top/fee", "Fake India Post delivery notice requesting ₹25 customs re-delivery fee via debit card.", "Kolkata", "MEDIUM", 28, now.minus(1, ChronoUnit.DAYS).toString()),
					new ScamReport(null, "DIGITAL_ARREST", "+91-70119-44820", "Fake TRAI & CBI officers threatening immediate SIM disconnection and digital arrest unless ₹1.8L moved to RBI escrow.", "Bengaluru", "HIGH", 44, now.minus(2, ChronoUnit.DAYS).toString()),
					new ScamReport(null, "UPI_SCAM", "olx-army-pay@ybl", "Fake buyer sent QR code on WhatsApp claiming scanning and entering UPI PIN is needed to receive ₹18,000.", "Mumbai", "MEDIUM", 29, now.minus(2, ChronoUnit.DAYS).minus(5, ChronoUnit.HOURS).toString()),
					new ScamReport(null, "PHISHING_URL", "https://hdfc-pan-update.click/auth", "Typosquatted HDFC NetBanking portal harvesting customer ID, IPIN, and credit card CVV.", "Hyderabad", "HIGH", 43, now.minus(3, ChronoUnit.DAYS).toString()),
					new ScamReport(null, "MALICIOUS_APK", "PM-Kisan-Benefit.apk", "Sideloaded APK disguised as government subsidy app requesting SYSTEM_ALERT_WINDOW and READ_CONTACTS.", "Kolkata", "HIGH", 37, now.minus(3, ChronoUnit.DAYS).minus(6, ChronoUnit.HOURS).toString()),
					new ScamReport(null, "PHISHING_SMS", "+91-90381-55210", "Electricity disconnection threat SMS urging victim to call fake helpline and install remote-access app.", "Delhi", "MEDIUM", 24, now.minus(4, ChronoUnit.DAYS).toString()),
					new ScamReport(null, "COURIER_PARCEL", "+91-88921-33410", "DHL customs clearance scam demanding ₹15,000 bond transfer to avoid non-bailable narcotics warrant.", "Mumbai", "LOW", 18, now.minus(5, ChronoUnit.DAYS).toString())
			);

			for (ScamReport item : seedList) {
				DocumentReference docRef = firestore.collection(ReportService.COLLECTION_SCAM_REPORTS).document();
				item.setId(docRef.getId());
				docRef.set(Objects.requireNonNull(reportService.toFirestoreMap(item))).get();
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted while seeding Firestore scam_reports", e);
		} catch (ExecutionException e) {
			throw new IllegalStateException("Failed to seed Firestore scam_reports", e);
		}
	}

	private void seedScenarios() {
		if (scenarioRepository.count() > 0) {
			return;
		}
		scenarioRepository.saveAll(List.of(
				buildDigitalArrestScenario(),
				buildFedExCustomsScenario(),
				buildUpiQrScamScenario()
		));
	}

	private Scenario buildDigitalArrestScenario() {
		Scenario scenario = new Scenario(
				"Digital Arrest: Fake CBI Video Call",
				"DIGITAL_ARREST",
				"Experience a high-pressure video call impersonating a CBI officer claiming your Aadhaar is linked to a money laundering case.",
				"HARD"
		);

		ScenarioStep step1 = new ScenarioStep(
				1,
				"This is Inspector Verma from CBI Cyber Crime Cell, Delhi. Your Aadhaar number is linked to a ₹4.2 Crore money laundering account. Do not disconnect this video call—you are now under Digital Arrest.",
				"Caller wears a khaki uniform in front of a blurry police banner, speaks rapidly, and demands you keep your camera on.",
				"Indian law enforcement agencies (CBI, Police, ED) NEVER conduct 'Digital Arrests' over WhatsApp or Skype video calls, nor do they issue arrest warrants on messaging apps.",
				"Authority Bias & Fear Induction"
		);
		step1.addChoice(new ScenarioChoice("A", "Panic, apologize, and keep the video call running while answering personal questions.", false, 35, "Complying keeps you trapped in their psychological isolation loop."));
		step1.addChoice(new ScenarioChoice("B", "Calmly state that Indian law has no 'Digital Arrest' provision, disconnect immediately, and verify via 1930.", true, -20, "Excellent! Disconnecting breaks the scammer's control and lets you verify through official channels."));
		step1.addChoice(new ScenarioChoice("C", "Ask them to send the arrest warrant PDF on WhatsApp so you can check it.", false, 15, "Scammers carry forged PDFs with official emblems to deepen the illusion."));

		ScenarioStep step2 = new ScenarioStep(
				2,
				"If you hang up, a local patrol team will arrest you in 30 minutes and freeze all family bank accounts. You must keep this investigation strictly confidential—do not tell anyone.",
				"Audio slightly lags behind lip movement; caller raises voice and shows a forged Supreme Court seal.",
				"Demanding absolute secrecy and isolation from family or lawyers is a classic social engineering tactic to prevent reality-checking.",
				"Isolation & Manufactured Urgency"
		);
		step2.addChoice(new ScenarioChoice("A", "Stay silent and lock your room so your family doesn't find out.", false, 30, "Isolation prevents trusted people from spotting the scam immediately."));
		step2.addChoice(new ScenarioChoice("B", "Put the call on speaker, involve a family member, or hang up and call local police directly.", true, -20, "Smart move! Involving someone else or calling official numbers shatters the secrecy trap."));
		step2.addChoice(new ScenarioChoice("C", "Share your bank account balance so they can see you are innocent.", false, 25, "Sharing financial details helps scammers tailor their extortion demand."));

		ScenarioStep step3 = new ScenarioStep(
				3,
				"To clear your name, transfer ₹2,50,000 into the RBI 'Safe Escrow Verification Account' for 2 hours. Once audited, the money will be refunded.",
				"Caller shares a personal or mule UPI/bank account and counts down a 5-minute deadline.",
				"The RBI and courts NEVER ask citizens to transfer funds to 'safe', 'escrow', or 'verification' accounts to prove innocence.",
				"Financial Trap & Sunk Cost Pressure"
		);
		step3.addChoice(new ScenarioChoice("A", "Transfer a smaller amount first to test if they refund it.", false, 40, "Any transfer is permanently lost and encourages further extortion."));
		step3.addChoice(new ScenarioChoice("B", "Refuse any transfer, block the number, and report the incident at cybercrime.gov.in or 1930.", true, -25, "Correct! No legitimate authority ever asks for money to clear an investigation."));
		step3.addChoice(new ScenarioChoice("C", "Ask for their badge number and promise to pay tomorrow.", false, 15, "Scammers fabricate fake badge IDs and will escalate threats tomorrow."));

		scenario.addStep(step1);
		scenario.addStep(step2);
		scenario.addStep(step3);
		return scenario;
	}

	private Scenario buildFedExCustomsScenario() {
		Scenario scenario = new Scenario(
				"FedEx / Customs Illegal Parcel Threat",
				"COURIER_PARCEL",
				"Navigate an automated IVR call claiming a parcel in your name containing illegal items was intercepted by Customs.",
				"MEDIUM"
		);

		ScenarioStep step1 = new ScenarioStep(
				1,
				"Automated IVR: 'This is FedEx Express. Your international parcel to Bangkok has been held by Mumbai Customs. Press 1 to speak to an officer.'",
				"Robotic voice with urgent tone; caller ID shows a random 10-digit mobile number.",
				"Legitimate courier companies do not use random mobile numbers to transfer callers directly to Customs or Narcotics officers.",
				"Urgency & Surprise Shock"
		);
		step1.addChoice(new ScenarioChoice("A", "Press 1 immediately to find out who misused my name.", false, 20, "Pressing 1 routes you to a live social-engineering agent."));
		step1.addChoice(new ScenarioChoice("B", "Hang up and check the official FedEx website or customer care independently.", true, -15, "Great! Always verify parcel status on the official carrier portal."));
		step1.addChoice(new ScenarioChoice("C", "Call back the 10-digit mobile number to argue.", false, 10, "Calling back confirms your number is active and engages the scammers."));

		ScenarioStep step2 = new ScenarioStep(
				2,
				"We found 5 fake passports and 200g of MDMA inside the box booked with your Aadhaar. Stay on the line while I connect you to Narcotics Control Bureau.",
				"Caller reads out a fake airway bill number and asks you to confirm your Aadhaar and address.",
				"Scammers invent terrifying contraband charges to trigger panic and bypass rational verification.",
				"Fear & Cognitive Overload"
		);
		step2.addChoice(new ScenarioChoice("A", "Confirm your full Aadhaar number and home address to prove it wasn't you.", false, 30, "Never confirm sensitive PII to an unverified caller."));
		step2.addChoice(new ScenarioChoice("B", "Refuse to share PII, end the call, and file a report if needed on cybercrime.gov.in.", true, -20, "Correct! Real law enforcement does not adjudicate narcotics cases over phone transfers."));
		step2.addChoice(new ScenarioChoice("C", "Offer to pay the courier return charges to cancel the parcel.", false, 25, "Paying any fee validates the scam and leads to larger extortion."));

		ScenarioStep step3 = new ScenarioStep(
				3,
				"To avoid immediate non-bailable warrant, download this 'Customs-Verify' APK or pay ₹45,000 clearance bond now.",
				"Caller sends a direct APK link on WhatsApp and insists on screen sharing.",
				"Never install APKs from messaging apps or enable screen sharing during financial/legal calls—this gives attackers full device control.",
				"Technical Exploitation & Coercion"
		);
		step3.addChoice(new ScenarioChoice("A", "Install the APK so they can verify your phone is clean.", false, 45, "The APK is spyware that steals SMS OTPs and banking credentials."));
		step3.addChoice(new ScenarioChoice("B", "Block the sender, never install unknown APKs, and report on Chakshu (Sanchar Saathi).", true, -25, "Well done! Reporting on Chakshu helps telecoms block scam numbers."));
		step3.addChoice(new ScenarioChoice("C", "Share your screen on AnyDesk without clicking anything.", false, 35, "Screen sharing lets attackers view OTPs and manipulate your banking apps."));

		scenario.addStep(step1);
		scenario.addStep(step2);
		scenario.addStep(step3);
		return scenario;
	}

	private Scenario buildUpiQrScamScenario() {
		Scenario scenario = new Scenario(
				"UPI Collect Request & QR Refund Scam",
				"UPI_SCAM",
				"Spot deceptive UPI collect requests and fake QR codes disguised as marketplace payments or customer refunds.",
				"EASY"
		);

		ScenarioStep step1 = new ScenarioStep(
				1,
				"Hi, I want to buy your sofa on OLX for ₹18,000. I'm in the Army and can't use normal bank transfer—I'll send a QR code; scan it and enter your UPI PIN to receive ₹18,000.",
				"Buyer sends a WhatsApp QR image and rushes you to scan it within 2 minutes.",
				"Golden Rule of UPI: Entering your UPI PIN is ONLY required to SEND money, NEVER to RECEIVE money.",
				"Authority Persona & Technical Misdirection"
		);
		step1.addChoice(new ScenarioChoice("A", "Scan the QR code and enter your UPI PIN to receive the ₹18,000.", false, 40, "Entering your UPI PIN authorizes a debit from your bank account!"));
		step1.addChoice(new ScenarioChoice("B", "Decline to scan any QR code to 'receive' funds and insist on standard UPI ID transfer or cash.", true, -20, "Spot on! Receiving money via UPI never requires scanning a QR or entering a PIN."));
		step1.addChoice(new ScenarioChoice("C", "Scan the QR code but enter ₹1 first to test.", false, 30, "Even ₹1 confirms your PIN flow and still debits your account."));

		ScenarioStep step2 = new ScenarioStep(
				2,
				"Okay, I sent a ₹18,000 payment link/collect request on your UPI app. Just tap 'Pay' and enter your PIN to accept the incoming money.",
				"Your UPI app pops up a 'Collect Request' banner saying 'Requested ₹18,000'.",
				"A UPI Collect Request always DEBITS the person who approves it with their PIN—it is never an incoming credit.",
				"UI Confusion & Urgency"
		);
		step2.addChoice(new ScenarioChoice("A", "Tap 'Pay' and enter PIN because the buyer said it's how business accounts work.", false, 40, "Tapping 'Pay' sends ₹18,000 out of your account to the scammer."));
		step2.addChoice(new ScenarioChoice("B", "Tap 'Decline' and 'Block & Report' on the collect request.", true, -20, "Excellent! Declining and reporting blocks the scammer's VPA."));
		step2.addChoice(new ScenarioChoice("C", "Ignore it for now and ask them to send it again.", false, 10, "Re-sending only gives them another chance to trick you."));

		ScenarioStep step3 = new ScenarioStep(
				3,
				"Wait—if you accidentally got debited ₹5,000, call our 'UPI Refund Desk' and install our support app to reverse it.",
				"Caller acts sympathetic and sends a fake toll-free helpline number.",
				"Scammers often run a secondary 'recovery scam' to drain remaining funds via remote-access apps.",
				"Sunk Cost & False Hope"
		);
		step3.addChoice(new ScenarioChoice("A", "Install the support app to get your refund faster.", false, 40, "Remote-access apps give scammers full control over your banking apps."));
		step3.addChoice(new ScenarioChoice("B", "Only contact your bank's official helpline or call 1930 immediately.", true, -25, "Correct! Calling 1930 within the golden hour helps freeze fraudulent transfers."));
		step3.addChoice(new ScenarioChoice("C", "Send another ₹5,000 so the system auto-reverses ₹10,000.", false, 45, "There is no such auto-reversal mechanism; this doubles your loss."));

		scenario.addStep(step1);
		scenario.addStep(step2);
		scenario.addStep(step3);
		return scenario;
	}
}
