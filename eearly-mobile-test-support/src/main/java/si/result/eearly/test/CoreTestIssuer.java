package si.result.eearly.test;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * Stands in for the mobile Keycloak realm: the core's JwtDecoder reads the OIDC discovery document
 * when the context starts, so something has to serve it. Listens on a random loopback port; the
 * signing key is generated for each JVM.
 */
final class CoreTestIssuer {

  static final String REALM = "eearly-mobile";

  private static CoreTestIssuer instance;

  private final RSAKey key;
  private final String serverUrl;

  private CoreTestIssuer() {
    try {
      key = new RSAKeyGenerator(2048).keyID("core-test").keyUse(KeyUse.SIGNATURE)
          .algorithm(JWSAlgorithm.RS256).generate();
      HttpServer server = HttpServer.create(
          new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
      serverUrl = "http://localhost:" + server.getAddress().getPort();
      String realmPath = "/realms/" + REALM;
      serve(server, realmPath + "/.well-known/openid-configuration", """
          {"issuer":"%1$s","jwks_uri":"%1$s/certs","subject_types_supported":["public"],\
          "response_types_supported":["code"],\
          "authorization_endpoint":"%1$s/auth","token_endpoint":"%1$s/token"}"""
          .formatted(issuerUri()));
      serve(server, realmPath + "/certs", new JWKSet(key.toPublicJWK()).toString());
      // The server's thread inherits the daemon flag, so it never keeps the JVM alive.
      Thread starter = new Thread(server::start, "core-test-issuer");
      starter.setDaemon(true);
      starter.start();
      starter.join();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    } catch (JOSEException e) {
      throw new IllegalStateException(e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(e);
    }
  }

  static synchronized CoreTestIssuer get() {
    if (instance == null) {
      instance = new CoreTestIssuer();
    }
    return instance;
  }

  String serverUrl() {
    return serverUrl;
  }

  String issuerUri() {
    return serverUrl + "/realms/" + REALM;
  }

  String sign(JWTClaimsSet claims) {
    try {
      SignedJWT jwt = new SignedJWT(
          new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(), claims);
      jwt.sign(new RSASSASigner(key));
      return jwt.serialize();
    } catch (JOSEException e) {
      throw new IllegalStateException(e);
    }
  }

  private static void serve(HttpServer server, String path, String json) {
    byte[] body = json.getBytes(StandardCharsets.UTF_8);
    server.createContext(path, exchange -> {
      try (exchange) {
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, body.length);
        exchange.getResponseBody().write(body);
      }
    });
  }
}
