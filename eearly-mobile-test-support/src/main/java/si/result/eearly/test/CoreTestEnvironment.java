package si.result.eearly.test;

import java.util.HashMap;
import java.util.Map;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.StandardEnvironment;
import org.testcontainers.containers.PostgreSQLContainer;
import si.result.eearly.config.CoreDefaultsEnvironmentPostProcessor;

/**
 * Supplies what a full mobile core context needs to start in a test, and migrates the
 * {@link CorePostgres} database. Use with
 * {@code @ContextConfiguration(initializers = CoreTestEnvironment.class)}.
 *
 * <p>The log file location is set by {@link CoreTestLoggingEnvironmentPostProcessor}.
 *
 * <p>Two property sources are added:
 * <ul>
 *   <li>fallbacks for every variable the core defaults require, below the application's own
 *       configuration. All values are fake; URLs point to this machine only.</li>
 *   <li>the database connection, the token issuer, random server ports and the sensor API URLs.
 *       These win over configuration files, so that a test never reaches a real system and parallel
 *       JVMs do not collide. Environment variables, system properties and test properties still win
 *       over them.</li>
 * </ul>
 */
public class CoreTestEnvironment
    implements ApplicationContextInitializer<ConfigurableApplicationContext> {

  /** The client id the core treats as the admin service in tests. */
  public static final String ADMIN_SERVICE_CLIENT_ID = "admin-service";

  private static final String OVERRIDES = "eearly-test-overrides";
  private static final String FALLBACKS = "eearly-test-fallbacks";
  private static final String NOWHERE = "http://localhost:1";
  private static final String FAKE_SECRET = "test";

  @Override
  public void initialize(ConfigurableApplicationContext context) {
    CorePostgres.migrate();
    MutablePropertySources sources = context.getEnvironment().getPropertySources();
    if (sources.contains(OVERRIDES)) {
      return;
    }

    MapPropertySource overrides = new MapPropertySource(OVERRIDES, overrides());
    if (sources.contains(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME)) {
      sources.addAfter(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME, overrides);
    } else {
      sources.addFirst(overrides);
    }

    MapPropertySource fallbacks = new MapPropertySource(FALLBACKS, fallbacks());
    if (sources.contains(CoreDefaultsEnvironmentPostProcessor.PROPERTY_SOURCE_NAME)) {
      sources.addBefore(CoreDefaultsEnvironmentPostProcessor.PROPERTY_SOURCE_NAME, fallbacks);
    } else {
      sources.addLast(fallbacks);
    }
  }

  private static Map<String, Object> overrides() {
    PostgreSQLContainer<?> postgres = CorePostgres.container();
    Map<String, Object> properties = new HashMap<>();
    properties.put("spring.datasource.url", postgres.getJdbcUrl());
    properties.put("spring.datasource.username", postgres.getUsername());
    properties.put("spring.datasource.password", postgres.getPassword());
    properties.put("spring.datasource.hikari.schema", CorePostgres.SCHEMA);
    properties.put("spring.security.oauth2.resourceserver.jwt.issuer-uri",
        CoreTestIssuer.get().issuerUri());
    // 0 = a random free port
    properties.put("grpc.server.port", "0");
    properties.put("server.port", "0");
    properties.put("sensor.dexcom.base-uri", NOWHERE);
    properties.put("sensor.ultrahuman.base-uri", NOWHERE);
    return properties;
  }

  private static Map<String, Object> fallbacks() {
    PostgreSQLContainer<?> postgres = CorePostgres.container();
    String keycloak = CoreTestIssuer.get().serverUrl();
    Map<String, Object> properties = new HashMap<>();
    properties.put("DB_URL", postgres.getJdbcUrl());
    properties.put("DB_USERNAME", postgres.getUsername());
    properties.put("DB_PASSWORD", postgres.getPassword());
    properties.put("KEYCLOAK_URL", keycloak);
    properties.put("KEYCLOAK_REALM", CoreTestIssuer.REALM);
    properties.put("KEYCLOAK_ADMIN_CLIENT_SECRET", FAKE_SECRET);
    properties.put("KEYCLOAK_ADMIN_SERVICE_CLIENT_ID", ADMIN_SERVICE_CLIENT_ID);
    properties.put("EHR_BASE_URL", NOWHERE + "/ehrbase/rest/openehr/v1");
    properties.put("EHR_KEYCLOAK_BASE_URL", NOWHERE);
    properties.put("EHR_KEYCLOAK_CLIENT_SECRET", FAKE_SECRET);
    properties.put("ONBOARDING_API_BASE_URL", NOWHERE + "/api/v1");
    properties.put("ONBOARDING_BASE_URL", NOWHERE + "/api/v1/onboarding");
    properties.put("MOBILE_APP_IOS_STORE_URL", NOWHERE + "/ios");
    properties.put("MOBILE_APP_ANDROID_STORE_URL", NOWHERE + "/android");
    properties.put("MOBILE_APP_STORE_FALLBACK_URL", NOWHERE + "/app");
    properties.put("MOBILE_KEYCLOAK_BASE_URL", NOWHERE);
    properties.put("MOBILE_KEYCLOAK_HOST", "localhost");
    return properties;
  }
}
