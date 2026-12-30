package si.result.eearly.test;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Replaces the core's calls to other systems (push provider, admin service, Keycloak, EHR server)
 * with recording fakes, registered as {@code @Primary}. Add with
 * {@code @Import(CoreFakePortsConfiguration.class)} to a full core context, autowire a fake by its
 * class to inspect it, and call its {@code reset()} between tests: the context is cached.
 */
@TestConfiguration(proxyBeanMethods = false)
public class CoreFakePortsConfiguration {

  @Bean
  @Primary
  public RecordingPushNotificationService recordingPushNotificationService() {
    return new RecordingPushNotificationService();
  }

  @Bean
  @Primary
  public RecordingAdminServiceClient recordingAdminServiceClient() {
    return new RecordingAdminServiceClient();
  }

  @Bean
  @Primary
  public RecordingKeycloakService recordingKeycloakService() {
    return new RecordingKeycloakService();
  }

  @Bean
  @Primary
  public RecordingEhrbaseClient recordingEhrbaseClient() {
    return new RecordingEhrbaseClient();
  }
}
