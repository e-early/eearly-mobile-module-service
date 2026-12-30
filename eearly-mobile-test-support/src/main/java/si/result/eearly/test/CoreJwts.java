package si.result.eearly.test;

import com.nimbusds.jwt.JWTClaimsSet;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import si.result.eearly.KeycloakJwtAuthenticationConverter;

/**
 * Access tokens shaped like the mobile realm's, converted to authentications the way the core
 * converts them for gRPC calls.
 *
 * <p>The token value ({@code getToken().getTokenValue()}) is signed and passes the real JwtDecoder
 * of a context started with {@link CoreTestEnvironment}, so it also works as a bearer token over
 * gRPC or HTTP.
 */
public final class CoreJwts {

  private static final String MOBILE_CLIENT_ID = "eearly-mobile";

  private CoreJwts() {
  }

  /** A patient: {@code sub} is the user id and there is no {@code client_id}. */
  public static JwtAuthenticationToken patient(UUID userId) {
    Map<String, Object> claims = new LinkedHashMap<>();
    claims.put("azp", MOBILE_CLIENT_ID);
    claims.put("preferred_username", "test-patient-" + userId);
    claims.put("given_name", "Test");
    claims.put("family_name", "Patient");
    claims.put("email", "patient-" + userId + "@example.invalid");
    return token(userId.toString(), claims);
  }

  /**
   * The admin service (client credentials) with the {@code client_id} the core expects in tests, and
   * the realm role {@code onboard-patient} that the onboarding REST endpoints require.
   */
  public static JwtAuthenticationToken adminService() {
    Map<String, Object> claims = clientClaims(CoreTestEnvironment.ADMIN_SERVICE_CLIENT_ID);
    claims.put("realm_access", Map.of("roles", List.of("onboard-patient")));
    return token(serviceAccountId(CoreTestEnvironment.ADMIN_SERVICE_CLIENT_ID), claims);
  }

  /** Some other service client, which must not pass the admin service rules. */
  public static JwtAuthenticationToken otherClient(String clientId) {
    return token(serviceAccountId(clientId), clientClaims(clientId));
  }

  private static Map<String, Object> clientClaims(String clientId) {
    Map<String, Object> claims = new LinkedHashMap<>();
    claims.put("azp", clientId);
    claims.put("client_id", clientId);
    claims.put("preferred_username", "service-account-" + clientId);
    return claims;
  }

  private static String serviceAccountId(String clientId) {
    return UUID.nameUUIDFromBytes(clientId.getBytes(StandardCharsets.UTF_8)).toString();
  }

  private static JwtAuthenticationToken token(String subject, Map<String, Object> claims) {
    CoreTestIssuer issuer = CoreTestIssuer.get();
    Instant issuedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    Instant expiresAt = issuedAt.plus(1, ChronoUnit.HOURS);

    JWTClaimsSet.Builder signed = new JWTClaimsSet.Builder()
        .issuer(issuer.issuerUri())
        .subject(subject)
        .issueTime(Date.from(issuedAt))
        .expirationTime(Date.from(expiresAt));
    claims.forEach(signed::claim);

    Jwt jwt = Jwt.withTokenValue(issuer.sign(signed.build()))
        .header("alg", "RS256")
        .issuer(issuer.issuerUri())
        .subject(subject)
        .issuedAt(issuedAt)
        .expiresAt(expiresAt)
        .claims(all -> all.putAll(claims))
        .build();
    return (JwtAuthenticationToken) new KeycloakJwtAuthenticationConverter("").convert(jwt);
  }
}
