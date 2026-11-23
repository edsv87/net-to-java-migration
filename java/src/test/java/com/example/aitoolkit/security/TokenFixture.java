package com.example.aitoolkit.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import tools.jackson.databind.json.JsonMapper;

/**
 * Builds real compact tokens without a JOSE library, so that the key sizes the .NET reference run
 * used (10 to 96 bytes) can be signed. Nothing here is a real secret: a secret is {@code "s"}
 * repeated.
 */
final class TokenFixture {

  static final Instant NOW = Instant.parse("2026-11-23T10:00:00Z");
  static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
  static final String ISSUER = "https://issuer.test";
  static final String AUDIENCE = "ai-toolkit-api";

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final Base64.Encoder BASE64URL = Base64.getUrlEncoder().withoutPadding();

  private TokenFixture() {}

  static String secret(int bytes) {
    return "s".repeat(bytes);
  }

  /** Epoch second of the given number of seconds after the fixed "now" (negative: before). */
  static long at(long secondsFromNow) {
    return NOW.plusSeconds(secondsFromNow).getEpochSecond();
  }

  /**
   * Valid claims, with the given {@code name, value, name, value...} replacing or adding; a null
   * value removes.
   */
  static Map<String, Object> claims(Object... overrides) {
    Map<String, Object> claims = new LinkedHashMap<>();
    claims.put("iss", ISSUER);
    claims.put("aud", AUDIENCE);
    claims.put("sub", "alice");
    claims.put("iat", at(0));
    claims.put("exp", at(3600));
    for (int i = 0; i < overrides.length; i += 2) {
      claims.put((String) overrides[i], overrides[i + 1]);
    }
    claims.values().removeIf(value -> value == null);
    return claims;
  }

  /**
   * A token signed with HMAC; {@code algorithm} is {@code HS256}, {@code HS384} or {@code HS512}.
   */
  static String signed(String algorithm, String secret, Map<String, Object> claims) {
    String input = signingInput(algorithm, claims);
    String hmac = "HmacSHA" + algorithm.substring(2);
    try {
      Mac mac = Mac.getInstance(hmac);
      mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), hmac));
      return input
          + "."
          + BASE64URL.encodeToString(mac.doFinal(input.getBytes(StandardCharsets.US_ASCII)));
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException(e);
    }
  }

  /** A token with the given header algorithm and signature text, signed by nobody. */
  static String withSignature(String algorithm, String signature, Map<String, Object> claims) {
    return signingInput(algorithm, claims) + "." + signature;
  }

  private static String signingInput(String algorithm, Map<String, Object> claims) {
    String header = JSON.writeValueAsString(Map.of("alg", algorithm, "typ", "JWT"));
    return encode(header) + "." + encode(JSON.writeValueAsString(claims));
  }

  private static String encode(String json) {
    return BASE64URL.encodeToString(json.getBytes(StandardCharsets.UTF_8));
  }
}
