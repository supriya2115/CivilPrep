package com.civilprep.civilprep;

import org.springframework.test.context.DynamicPropertyRegistry;

import java.util.regex.Pattern;

public final class TestDatabaseConfiguration {

    private static final Pattern SAFE_TEST_DATABASE_URL = Pattern.compile(
            "jdbc:mysql://(?:localhost|127\\.0\\.0\\.1):3306/civilprep_test_[A-Za-z0-9_]+"
    );

    private TestDatabaseConfiguration() {
    }

    public static void register(DynamicPropertyRegistry registry) {
        String url = System.getenv("CIVILPREP_TEST_DB_URL");
        if (url == null || !SAFE_TEST_DATABASE_URL.matcher(url).matches()) {
            throw new IllegalStateException(
                    "CIVILPREP_TEST_DB_URL must target a loopback MySQL schema named civilprep_test_*."
            );
        }

        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.username", () -> environmentValueOrDefault(
                "CIVILPREP_TEST_DB_USERNAME",
                "root"
        ));
        registry.add("spring.datasource.password", () -> environmentValueOrDefault(
                "CIVILPREP_TEST_DB_PASSWORD",
                ""
        ));
        registry.add("spring.flyway.enabled", () -> true);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
    }

    private static String environmentValueOrDefault(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null ? defaultValue : value;
    }
}
