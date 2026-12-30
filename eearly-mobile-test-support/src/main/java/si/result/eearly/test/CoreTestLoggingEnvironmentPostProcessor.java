package si.result.eearly.test;

import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Puts the log file of Spring Boot tests under {@code target/test-logs}, unless
 * {@code LOGGING_FILE_PATH} is set. Registered in {@code META-INF/spring.factories}, so it applies
 * whenever this library is on the classpath: logging starts before context initializers such as
 * {@link CoreTestEnvironment} run.
 */
public class CoreTestLoggingEnvironmentPostProcessor implements EnvironmentPostProcessor {

  @Override
  public void postProcessEnvironment(ConfigurableEnvironment environment,
      SpringApplication application) {
    environment.getPropertySources().addLast(new MapPropertySource("eearly-test-logging",
        Map.of("LOGGING_FILE_PATH", "target/test-logs/eearly-mobile.log")));
  }
}
