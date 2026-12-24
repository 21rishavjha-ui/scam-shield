package com.cyberguard.scamshield.repository;

import com.cyberguard.scamshield.model.Scenario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for {@link Scenario} entities.
 */
@Repository
public interface ScenarioRepository extends JpaRepository<Scenario, Long> {
}
