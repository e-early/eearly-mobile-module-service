package si.result.eearly.test;

import org.flywaydb.core.Flyway;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * The PostgreSQL database of the core tests: one container per JVM, started on first use and removed
 * by Testcontainers when the JVM ends. All tests of a JVM share its data.
 *
 * <p>The image is {@value #DEFAULT_IMAGE}; the system property {@value #IMAGE_PROPERTY} overrides it
 * with a PostgreSQL compatible image.
 */
public final class CorePostgres {

  public static final String IMAGE_PROPERTY = "eearly.test.postgres-image";
  public static final String DEFAULT_IMAGE = "postgres:16-alpine";

  /** The schema of the core tables, the same one the application's FlywayInitializer uses. */
  public static final String SCHEMA = "eearly_mobile";

  private static final String MIGRATIONS = "db/migration/common";

  private static PostgreSQLContainer<?> container;
  private static boolean migrated;

  private CorePostgres() {
  }

  /** The running container. */
  public static synchronized PostgreSQLContainer<?> container() {
    if (container == null) {
      PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(
          DockerImageName.parse(System.getProperty(IMAGE_PROPERTY, DEFAULT_IMAGE))
              .asCompatibleSubstituteFor("postgres"));
      postgres.start();
      container = postgres;
    }
    return container;
  }

  /**
   * Applies the core migrations to {@link #SCHEMA}, once per JVM. Needed because the application's
   * FlywayInitializer is not part of the core libraries; where it does run, it finds nothing to do.
   */
  public static synchronized void migrate() {
    if (!migrated) {
      PostgreSQLContainer<?> postgres = container();
      Flyway.configure()
          .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
          .locations(MIGRATIONS)
          .schemas(SCHEMA)
          .load()
          .migrate();
      migrated = true;
    }
  }

  /**
   * For a {@code @DynamicPropertySource} method: migrates the database and registers everything the
   * core needs to connect to it. Not needed with {@link CoreTestEnvironment}.
   */
  public static void registerProperties(DynamicPropertyRegistry registry) {
    migrate();
    PostgreSQLContainer<?> postgres = container();
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
    registry.add("spring.datasource.username", postgres::getUsername);
    registry.add("spring.datasource.password", postgres::getPassword);
    registry.add("spring.datasource.driverClassName", postgres::getDriverClassName);
    registry.add("spring.datasource.hikari.schema", () -> SCHEMA);
  }
}
