package com.example.aitoolkit.security;

import com.example.aitoolkit.config.AuthProperties;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoderInitializationException;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.MappedJwtClaimSetConverter;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.SupplierJwtDecoder;

/**
 * Token validation as in the .NET JWT bearer handler. With a secret, tokens are checked against the
 * symmetric key and the authority is never contacted. Without one, the signing keys come from the
 * authority's metadata, fetched on first use so that a placeholder or unreachable authority does
 * not block startup.
 */
@Configuration(proxyBeanMethods = false)
public class JwtDecoderConfiguration {

  private static final Duration CLOCK_SKEW = Duration.ofMinutes(5);

  @Bean
  JwtDecoder jwtDecoder(AuthProperties auth, Clock clock) {
    OAuth2TokenValidator<Jwt> validator = validator(auth, clock);
    return auth.secret().isEmpty()
        ? authorityDecoder(auth, validator)
        : secretDecoder(auth.secret(), validator);
  }

  static OAuth2TokenValidator<Jwt> validator(AuthProperties auth, Clock clock) {
    JwtTimestampValidator timestamps = new JwtTimestampValidator(CLOCK_SKEW);
    timestamps.setClock(clock);
    timestamps.setAllowEmptyExpiryClaim(false);
    return new DelegatingOAuth2TokenValidator<>(
        timestamps,
        new JwtIssuerValidator(auth.issuer()),
        new JwtClaimValidator<List<String>>(
            JwtClaimNames.AUD, audience -> audience != null && audience.contains(auth.audience())));
  }

  private static JwtDecoder secretDecoder(String secret, OAuth2TokenValidator<Jwt> validator) {
    DefaultJWTProcessor<SecurityContext> processor = new DefaultJWTProcessor<>();
    processor.setJWSKeySelector(new HmacKeySelector(secret));
    // Time claims are checked by the validator above (5 minutes of skew); the library's own 60
    // second check must not run in addition.
    processor.setJWTClaimsSetVerifier((claims, context) -> {});
    NimbusJwtDecoder decoder = new NimbusJwtDecoder(processor);
    configure(decoder, validator);
    return decoder;
  }

  /**
   * .NET never looks at {@code iat}, and the reference run accepted tokens that expire before they
   * were issued. {@code Jwt} refuses such a token, so the claim is dropped while it is converted.
   */
  private static void configure(NimbusJwtDecoder decoder, OAuth2TokenValidator<Jwt> validator) {
    decoder.setClaimSetConverter(
        MappedJwtClaimSetConverter.withDefaults(Map.of(JwtClaimNames.IAT, value -> null)));
    decoder.setJwtValidator(validator);
  }

  private static JwtDecoder authorityDecoder(
      AuthProperties auth, OAuth2TokenValidator<Jwt> validator) {
    SupplierJwtDecoder lazy = new SupplierJwtDecoder(() -> fromMetadata(auth, validator));
    return token -> {
      try {
        return lazy.decode(token);
      } catch (JwtDecoderInitializationException e) {
        // .NET turns any failure while validating a token into 401, so the token is just rejected.
        throw new BadJwtException("The signing keys of the authority are not available", e);
      }
    };
  }

  private static NimbusJwtDecoder fromMetadata(
      AuthProperties auth, OAuth2TokenValidator<Jwt> validator) {
    if (auth.requireHttpsMetadata()
        && !auth.authority().toLowerCase(Locale.ROOT).startsWith("https://")) {
      throw new IllegalStateException("The metadata address of the authority must use HTTPS");
    }
    NimbusJwtDecoder decoder = JwtDecoders.fromOidcIssuerLocation(auth.authority());
    configure(decoder, validator);
    return decoder;
  }
}
