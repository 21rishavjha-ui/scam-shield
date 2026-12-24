package com.cyberguard.scamshield;

import com.cyberguard.scamshield.config.DataSeeder;
import com.cyberguard.scamshield.repository.ScenarioRepository;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class ScamShieldApplicationTests {

	@MockitoBean
	private FirebaseApp firebaseApp;

	@MockitoBean
	private Firestore firestore;

	@MockitoBean
	private DataSeeder dataSeeder;

	@Autowired
	private ScenarioRepository scenarioRepository;

	@Test
	void contextLoads() {
		assertThat(scenarioRepository).isNotNull();
	}
}
