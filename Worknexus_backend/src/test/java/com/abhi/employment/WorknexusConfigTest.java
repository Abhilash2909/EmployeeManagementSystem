package com.abhi.employment;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class WorknexusConfigTest {
    private final ApplicationContextRunner config = new ApplicationContextRunner()
            .withPropertyValues("spring.config.location=file:src/main/resources/application.properties")
            .withInitializer(new ConfigDataApplicationContextInitializer());

    @Test
    void legacyEnvSettingsStillResolve() {
        config.withPropertyValues(
                "EMS_ADMIN_PASSWORD=legacy-test-password",
                "EMS_AI_PROVIDER=groq",
                "OPENAI_TIMEOUT_SECONDS=60",
                "CORS_ALLOWED_ORIGINS=http://localhost:3100",
                "DB_URL=jdbc:mysql://localhost:3306/existing_schema",
                "JWT_SECRET=existing-test-secret")
                .run(context -> {
                    var env = context.getEnvironment();
                    assertThat(env.getProperty("worknexus.bootstrap.admin-password")).isEqualTo("legacy-test-password");
                    assertThat(env.getProperty("worknexus.ai.provider")).isEqualTo("groq");
                    assertThat(env.getProperty("worknexus.ai.timeout-seconds")).isEqualTo("60");
                    assertThat(env.getProperty("worknexus.cors.allowed-origins")).isEqualTo("http://localhost:3100");
                    assertThat(env.getProperty("spring.datasource.url")).isEqualTo("jdbc:mysql://localhost:3306/existing_schema");
                    assertThat(env.getProperty("jwt.secret")).isEqualTo("existing-test-secret");
                });
    }

    @Test
    void legacySpringPropertiesStillResolve() {
        config.withPropertyValues(
                "ems.bootstrap.admin-password=legacy-spring-password",
                "ems.ai.provider=groq",
                "ems.ai.timeout-seconds=75",
                "ems.cors.allowed-origins=http://localhost:3200")
                .run(context -> {
                    var env = context.getEnvironment();
                    assertThat(env.getProperty("worknexus.bootstrap.admin-password")).isEqualTo("legacy-spring-password");
                    assertThat(env.getProperty("worknexus.ai.provider")).isEqualTo("groq");
                    assertThat(env.getProperty("worknexus.ai.timeout-seconds")).isEqualTo("75");
                    assertThat(env.getProperty("worknexus.cors.allowed-origins")).isEqualTo("http://localhost:3200");
                });
    }

    @Test
    void newEnvSettingsResolveWithoutLegacySettings() {
        config.withPropertyValues(
                "WORKNEXUS_ADMIN_PASSWORD=current-test-password",
                "WORKNEXUS_AI_PROVIDER=groq",
                "WORKNEXUS_AI_TIMEOUT_SECONDS=35",
                "WORKNEXUS_CORS_ALLOWED_ORIGINS=http://localhost:3301")
                .run(context -> {
                    var env = context.getEnvironment();
                    assertThat(env.getProperty("worknexus.bootstrap.admin-password")).isEqualTo("current-test-password");
                    assertThat(env.getProperty("worknexus.ai.provider")).isEqualTo("groq");
                    assertThat(env.getProperty("worknexus.ai.timeout-seconds")).isEqualTo("35");
                    assertThat(env.getProperty("worknexus.cors.allowed-origins")).isEqualTo("http://localhost:3301");
                });
    }

    @Test
    void newSettingsOverrideLegacyIncludingEmptyBootstrapPassword() {
        config.withPropertyValues(
                "EMS_ADMIN_PASSWORD=legacy-test-password",
                "WORKNEXUS_ADMIN_PASSWORD=",
                "EMS_AI_PROVIDER=openai",
                "WORKNEXUS_AI_PROVIDER=groq",
                "EMS_AI_TIMEOUT_SECONDS=60",
                "WORKNEXUS_AI_TIMEOUT_SECONDS=30",
                "CORS_ALLOWED_ORIGINS=http://localhost:3100",
                "WORKNEXUS_CORS_ALLOWED_ORIGINS=http://localhost:3200")
                .run(context -> {
                    var env = context.getEnvironment();
                    assertThat(env.getProperty("worknexus.bootstrap.admin-password")).isEmpty();
                    assertThat(env.getProperty("worknexus.ai.provider")).isEqualTo("groq");
                    assertThat(env.getProperty("worknexus.ai.timeout-seconds")).isEqualTo("30");
                    assertThat(env.getProperty("worknexus.cors.allowed-origins")).isEqualTo("http://localhost:3200");
                });
    }
}
