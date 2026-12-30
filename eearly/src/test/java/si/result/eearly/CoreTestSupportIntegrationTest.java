package si.result.eearly;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.UUID;
import javax.sql.DataSource;
import net.devh.boot.grpc.server.config.GrpcServerProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.ContextConfiguration;
import si.result.eearly.admin.AdminServiceClient;
import si.result.eearly.domain.UserPrincipal;
import si.result.eearly.ehr.EhrbaseClient;
import si.result.eearly.facade.ProfileServiceGrpcFacade;
import si.result.eearly.genproto.UpdateLanguageRequest;
import si.result.eearly.genproto.UpsertProfileRequest;
import si.result.eearly.repository.MeasurementTypeRepository;
import si.result.eearly.repository.ProfileRepository;
import si.result.eearly.repository.ScheduleRepository;
import si.result.eearly.service.KeycloakService;
import si.result.eearly.service.MeasurementService;
import si.result.eearly.service.ScheduleService;
import si.result.eearly.service.UserPrincipalService;
import si.result.eearly.service.push.PushNotificationService;
import si.result.eearly.test.CoreFakePortsConfiguration;
import si.result.eearly.test.CoreJwts;
import si.result.eearly.test.CoreMeasurementType;
import si.result.eearly.test.CorePostgres;
import si.result.eearly.test.CoreSecurity;
import si.result.eearly.test.CoreTestEnvironment;
import si.result.eearly.test.MeasurementBuilder;
import si.result.eearly.test.ProfileBuilder;
import si.result.eearly.test.RecordingAdminServiceClient;
import si.result.eearly.test.RecordingEhrbaseClient;
import si.result.eearly.test.RecordingKeycloakService;
import si.result.eearly.test.RecordingPushNotificationService;
import si.result.eearly.test.ScheduleBuilder;
import si.result.eearly.test.TestCaretaker;

/**
 * Starts the whole application with the published test fixtures, as an add-on's test would. The
 * context is closed afterwards: while it stays cached, later tests keep its logging configuration.
 */
@DirtiesContext
@SpringBootTest(classes = EearlyApplication.class)
@ContextConfiguration(initializers = CoreTestEnvironment.class)
@Import(CoreFakePortsConfiguration.class)
class CoreTestSupportIntegrationTest {

  @Autowired private JdbcTemplate jdbc;
  @Autowired private Environment environment;
  @Autowired private DataSource dataSource;
  @Autowired private MeasurementTypeRepository measurementTypes;
  @Autowired private ProfileRepository profiles;
  @Autowired private ScheduleRepository schedules;
  @Autowired private ProfileServiceGrpcFacade profileFacade;
  @Autowired private MeasurementService measurementService;
  @Autowired private ScheduleService scheduleService;
  @Autowired private UserPrincipalService userPrincipalService;
  @Autowired private AuthenticationManager grpcAuthenticationManager;
  @Autowired private GrpcServerProperties grpcServer;

  @Autowired private PushNotificationService pushPort;
  @Autowired private AdminServiceClient adminPort;
  @Autowired private KeycloakService keycloakPort;
  @Autowired private EhrbaseClient ehrPort;

  @Autowired private RecordingPushNotificationService push;
  @Autowired private RecordingAdminServiceClient admin;
  @Autowired private RecordingKeycloakService keycloak;
  @Autowired private RecordingEhrbaseClient ehr;

  @BeforeEach
  void resetFakes() {
    push.reset();
    admin.reset();
    keycloak.reset();
    ehr.reset();
  }

  @Test
  void coreMigrationsRanAndMeasurementTypesMatchTheSeed() {
    assertThat(jdbc.queryForObject(
        "select count(*) from " + CorePostgres.SCHEMA + ".flyway_schema_history where success",
        Integer.class)).isPositive();

    var seeded = measurementTypes.findAll();
    assertThat(seeded).hasSize(CoreMeasurementType.values().length);
    assertThat(seeded).usingRecursiveFieldByFieldElementComparatorIgnoringFields(
            "deviceList", "scheduleEntryList")
        .containsExactlyInAnyOrderElementsOf(Arrays.stream(CoreMeasurementType.values())
            .map(CoreMeasurementType::reference)
            .toList());
  }

  @Test
  void logFileIsUnderTarget() {
    assertThat(environment.getProperty("logging.file.name"))
        .isEqualTo("target/test-logs/eearly-mobile.log");
  }

  @Test
  void fakesReplaceTheRealPorts() {
    assertThat(pushPort).isSameAs(push);
    assertThat(adminPort).isSameAs(admin);
    assertThat(keycloakPort).isSameAs(keycloak);
    assertThat(ehrPort).isSameAs(ehr);
  }

  @Test
  void grpcServerTakesARandomPortInsteadOfTheDefault() {
    // The server writes the port it got back into its properties.
    assertThat(grpcServer.getPort()).isPositive().isNotEqualTo(8082);
  }

  @Test
  void tokensPassTheRealDecoderAndAdminServiceRule() {
    var adminServiceOnly = WebSecurityConfiguration.adminServiceOnly(
        CoreTestEnvironment.ADMIN_SERVICE_CLIENT_ID);
    UUID userId = UUID.randomUUID();

    assertThat(adminServiceOnly.test(decoded(CoreJwts.adminService()), null)).isTrue();
    assertThat(adminServiceOnly.test(decoded(CoreJwts.patient(userId)), null)).isFalse();
    assertThat(adminServiceOnly.test(decoded(CoreJwts.otherClient("other-client")), null)).isFalse();
  }

  @Test
  void patientTokenYieldsTheUserIdAndTheContextIsRestored() {
    UUID userId = UUID.randomUUID();

    UserPrincipal principal = CoreSecurity.callAs(CoreJwts.patient(userId),
        userPrincipalService::getUserPrincipal);

    assertThat(principal.getId()).isEqualTo(userId.toString());
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
  }

  @Test
  void facadeCallsAsPatientReachTheFakes() {
    UUID userId = UUID.randomUUID();
    JwtAuthenticationToken patient = CoreJwts.patient(userId);

    CoreSecurity.runAs(patient, () -> {
      profileFacade.upsertProfile(UpsertProfileRequest.getDefaultInstance());
      profileFacade.updateLanguage(UpdateLanguageRequest.newBuilder().setLanguage("en").build());
    });

    assertThat(ehr.ehrs()).containsExactly(userId);
    assertThat(admin.languageChanges())
        .containsExactly(new RecordingAdminServiceClient.LanguageChange(userId, "en"));
    assertThat(profiles.findById(userId)).get()
        .extracting(profile -> profile.getLanguage()).isEqualTo("en");
  }

  @Test
  void measurementAndScheduleBuildersWorkWithTheCoreServices() {
    var patient = profiles.save(ProfileBuilder.profile().build());
    var schedule = schedules.save(ScheduleBuilder.schedule(TestCaretaker.insert(dataSource))
        .patients(patient)
        .measurements(CoreMeasurementType.HEART_RATE, CoreMeasurementType.BODY_WEIGHT)
        .build());

    measurementService.addBatchMeasurements(MeasurementBuilder.measurement(patient.getUserId())
        .batch(CoreMeasurementType.BLOOD_PRESSURE_SYSTOLIC,
            CoreMeasurementType.BLOOD_PRESSURE_DIASTOLIC));
    scheduleService.notifyAboutNewSchedules(schedule.getId());

    assertThat(ehr.contributions()).singleElement()
        .extracting(RecordingEhrbaseClient.Contribution::ehrId).isEqualTo(patient.getUserId());
    assertThat(push.newSchedules()).singleElement()
        .extracting(sent -> sent.getId()).isEqualTo(schedule.getId());
  }

  /** What the application does with a bearer token of a gRPC call. */
  private Authentication decoded(JwtAuthenticationToken token) {
    Authentication authentication = grpcAuthenticationManager.authenticate(
        new BearerTokenAuthenticationToken(token.getToken().getTokenValue()));
    assertThat(((Jwt) authentication.getPrincipal()).getSubject()).isEqualTo(token.getName());
    return authentication;
  }
}
