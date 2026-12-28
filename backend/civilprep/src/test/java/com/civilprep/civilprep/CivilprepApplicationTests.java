package com.civilprep.civilprep;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@EnabledIfEnvironmentVariable(
		named = "CIVILPREP_TEST_DB_URL",
		matches = "jdbc:mysql://(?:localhost|127\\.0\\.0\\.1):3306/civilprep_test_[A-Za-z0-9_]+"
)
@SpringBootTest(properties = "civilprep.mock-test.seed-enabled=false")
class CivilprepApplicationTests {

	@DynamicPropertySource
	static void configureTestDatabase(DynamicPropertyRegistry registry) {
		TestDatabaseConfiguration.register(registry);
	}

	@Test
	void contextLoads() {
	}

}
