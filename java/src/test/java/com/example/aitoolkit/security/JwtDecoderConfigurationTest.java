package com.example.aitoolkit.security;

import static com.example.aitoolkit.security.TokenFixture.AUDIENCE;
import static com.example.aitoolkit.security.TokenFixture.CLOCK;
import static com.example.aitoolkit.security.TokenFixture.ISSUER;
import static com.example.aitoolkit.security.TokenFixture.at;
import static com.example.aitoolkit.security.TokenFixture.claims;
import static com.example.aitoolkit.security.TokenFixture.secret;
import static com.example.aitoolkit.security.TokenFixture.signed;
import static com.example.aitoolkit.security.TokenFixture.withSignature;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.aitoolkit.config.AuthProperties;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

/**
 * Token rules with a symmetric secret: RR-14 to RR-17 of the test strategy, and the short-secret
 * observations of the reference run (cases F.001, G.001, G.002, A.062, E.003).
 */
class JwtDecoderConfigurationTest {

  private static final String SECRET = secret(48);

  private final JwtDecoderConfiguration configuration = new JwtDecoderConfiguration();

  private JwtDecoder decoderFor(String secret) {
    return decoderFor(secret, "http://127.0.0.1:9");
  }

  private JwtDecoder decoderFor(String secret, String authority) {
    return configuration.jwtDecoder(
        new AuthProperties(authority, AUDIENCE, ISSUER, secret, false, false), CLOCK);
  }

  private Jwt accepted(JwtDecoder decoder, String token) {
    return decoder.decode(token);
  }

  private void assertRejected(JwtDecoder decoder, String token) {
    assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
  }

  // ---- algorithms and key size (RR-15, RR-16) -------------------------------------------------

  @ParameterizedTest(name = "{0} is accepted with a {1}-byte secret")
  @CsvSource({
    "HS256, 48", // A.0xx: observed
    "HS384, 48", // observed
    "HS512, 96", // observed (E.003)
    "HS256, 32", // boundary, decided by a human
    "HS384, 49",
    "HS512, 64" // boundary, inferred
  })
  void acceptsTheHmacFamilyWhenTheKeyIsAsLongAsTheHash(String algorithm, int secretBytes) {
    String secret = secret(secretBytes);

    Jwt jwt = accepted(decoderFor(secret), signed(algorithm, secret, claims()));

    assertThat(jwt.getClaimAsString("sub")).isEqualTo("alice");
  }

  @ParameterizedTest(name = "{0} is rejected with a {1}-byte secret")
  @CsvSource({
    "HS256, 10", // F.001, observed
    "HS256, 20", // G.001, observed
    "HS384, 20", // G.002, observed
    "HS512, 48", // A.062, observed
    "HS256, 31", // boundary, inferred
    "HS384, 47", // boundary, inferred
    "HS512, 63" // boundary, inferred
  })
  void rejectsAKeyShorterThanTheHash(String algorithm, int secretBytes) {
    String secret = secret(secretBytes);

    assertRejected(decoderFor(secret), signed(algorithm, secret, claims()));
  }

  @Test
  void rejectsATokenSignedWithAnotherSecret() {
    assertRejected(decoderFor(SECRET), signed("HS256", secret(49), claims()));
  }

  @Test
  void rejectsATokenWhoseSignatureWasTamperedWith() {
    String token = signed("HS256", SECRET, claims());
    String tampered = token.substring(0, token.length() - 2) + "AA";

    assertRejected(decoderFor(SECRET), tampered);
  }

  @Test
  void rejectsAnUnsignedTokenWithAlgorithmNone() {
    assertRejected(decoderFor(SECRET), withSignature("none", "", claims()));
  }

  @ParameterizedTest(name = "alg {0} is rejected")
  @CsvSource({"RS256", "ES256", "PS256", "HS1"})
  void rejectsAnyAlgorithmOutsideTheHmacFamily(String algorithm) {
    assertRejected(decoderFor(SECRET), withSignature(algorithm, "AAAA", claims()));
  }

  @Test
  void rejectsATextThatIsNotAToken() {
    assertRejected(decoderFor(SECRET), "garbage");
  }

  // ---- claims (RR-14, RR-15) ------------------------------------------------------------------

  @Test
  void rejectsAWrongIssuer() {
    assertRejected(decoderFor(SECRET), signed("HS256", SECRET, claims("iss", "https://other")));
  }

  @Test
  void rejectsAMissingIssuer() {
    assertRejected(decoderFor(SECRET), signed("HS256", SECRET, claims("iss", null)));
  }

  @Test
  void comparesTheIssuerAsPlainTextEvenWhenItIsNotAUrl() {
    JwtDecoder decoder =
        configuration.jwtDecoder(
            new AuthProperties("", AUDIENCE, "my-issuer", SECRET, false, false), CLOCK);

    assertThat(accepted(decoder, signed("HS256", SECRET, claims("iss", "my-issuer"))).getSubject())
        .isEqualTo("alice");
  }

  @Test
  void rejectsAWrongAudience() {
    assertRejected(decoderFor(SECRET), signed("HS256", SECRET, claims("aud", "other")));
  }

  @Test
  void rejectsAMissingAudience() {
    assertRejected(decoderFor(SECRET), signed("HS256", SECRET, claims("aud", null)));
  }

  @Test
  void acceptsAnAudienceArrayThatContainsTheAudience() {
    String token = signed("HS256", SECRET, claims("aud", List.of("first", AUDIENCE)));

    assertThat(accepted(decoderFor(SECRET), token).getAudience()).contains(AUDIENCE);
  }

  @Test
  void rejectsAnAudienceArrayWithoutTheAudience() {
    assertRejected(
        decoderFor(SECRET), signed("HS256", SECRET, claims("aud", List.of("first", "second"))));
  }

  @Test
  void rejectsATokenWithoutExpiration() {
    assertRejected(decoderFor(SECRET), signed("HS256", SECRET, claims("exp", null)));
  }

  @ParameterizedTest(name = "exp {0} seconds from now: accepted")
  @CsvSource({"-120", "-299", "3600"})
  void acceptsATokenThatExpiredWithinTheFiveMinutesOfSkew(long expSeconds) {
    String token = signed("HS256", SECRET, claims("exp", at(expSeconds)));

    assertThat(accepted(decoderFor(SECRET), token).getSubject()).isEqualTo("alice");
  }

  @ParameterizedTest(name = "exp {0} seconds from now: rejected")
  @CsvSource({"-301", "-360", "-3600"})
  void rejectsATokenThatExpiredBeyondTheSkew(long expSeconds) {
    assertRejected(decoderFor(SECRET), signed("HS256", SECRET, claims("exp", at(expSeconds))));
  }

  @ParameterizedTest(name = "nbf {0} seconds from now: accepted")
  @CsvSource({"120", "299", "-60"})
  void acceptsATokenThatIsNotValidYetWithinTheSkew(long nbfSeconds) {
    String token = signed("HS256", SECRET, claims("nbf", at(nbfSeconds)));

    assertThat(accepted(decoderFor(SECRET), token).getSubject()).isEqualTo("alice");
  }

  @ParameterizedTest(name = "nbf {0} seconds from now: rejected")
  @CsvSource({"301", "600"})
  void rejectsATokenThatIsNotValidYetBeyondTheSkew(long nbfSeconds) {
    assertRejected(decoderFor(SECRET), signed("HS256", SECRET, claims("nbf", at(nbfSeconds))));
  }

  // ---- the authority (RR-17) -------------------------------------------------------------------

  @ParameterizedTest(name = "authority \"{0}\" does not matter when a secret is set")
  @CsvSource(
      value = {"http://127.0.0.1:9", "https://your-identity-provider.com", "''"},
      quoteCharacter = '\'')
  void validatesWithTheSecretWhateverTheAuthority(String authority) {
    JwtDecoder decoder = decoderFor(SECRET, authority);

    assertThat(accepted(decoder, signed("HS256", SECRET, claims())).getSubject())
        .isEqualTo("alice");
  }

  @Test
  void startsWithoutContactingAnUnreachableAuthorityWhenThereIsNoSecret() {
    assertThatCode(() -> decoderFor("", "http://127.0.0.1:9")).doesNotThrowAnyException();
  }

  @Test
  void rejectsATokenWhenTheAuthorityCannotBeReached() {
    JwtDecoder decoder = decoderFor("", "http://127.0.0.1:9");

    assertThatThrownBy(() -> decoder.decode(signed("HS256", SECRET, claims())))
        .isInstanceOf(JwtException.class)
        .hasMessageContaining("authority");
  }

  @Test
  void rejectsATokenWhenThereIsNeitherSecretNorAuthority() {
    JwtDecoder decoder = decoderFor("", "");

    assertRejected(decoder, signed("HS256", SECRET, claims()));
  }

  @Test
  void requiresAnHttpsAuthorityWhenHttpsMetadataIsRequired() {
    JwtDecoder decoder =
        configuration.jwtDecoder(
            new AuthProperties("http://127.0.0.1:9", AUDIENCE, ISSUER, "", true, false), CLOCK);

    assertThatThrownBy(() -> decoder.decode(signed("HS256", SECRET, claims())))
        .isInstanceOf(JwtException.class)
        .hasRootCauseMessage("The metadata address of the authority must use HTTPS");
  }
}
