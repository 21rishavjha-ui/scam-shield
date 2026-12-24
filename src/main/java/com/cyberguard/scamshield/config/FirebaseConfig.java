package com.cyberguard.scamshield.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.cloud.FirestoreClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;

/**
 * Firebase & Google Cloud Firestore configuration.
 *
 * <p>Initializes {@link FirebaseApp} once from {@code classpath:firebase-service-account.json}
 * with a guard check so Spring Boot DevTools restarts do not re-initialize the app,
 * and exposes {@link Firestore} as a Spring {@link Bean}.</p>
 */
@Configuration
public class FirebaseConfig {

	private static final String SERVICE_ACCOUNT_PATH = "firebase-service-account.json";

	@Bean
	public FirebaseApp firebaseApp() throws IOException {
		if (!FirebaseApp.getApps().isEmpty()) {
			return FirebaseApp.getInstance();
		}

		ClassPathResource resource = new ClassPathResource(SERVICE_ACCOUNT_PATH);
		if (!resource.exists()) {
			throw new IllegalStateException(
					"Missing classpath:" + SERVICE_ACCOUNT_PATH
							+ ". Place your Firebase service account JSON at src/main/resources/" + SERVICE_ACCOUNT_PATH);
		}

		try (InputStream serviceAccount = resource.getInputStream()) {
			FirebaseOptions options = FirebaseOptions.builder()
					.setCredentials(GoogleCredentials.fromStream(serviceAccount))
					.build();
			return FirebaseApp.initializeApp(options);
		}
	}

	@Bean
	public Firestore firestore(FirebaseApp firebaseApp) {
		return FirestoreClient.getFirestore(firebaseApp);
	}
}
