package com.example.aitoolkit.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** RR-18 (amendment A-01): the creator name comes only from {@code unique_name}. */
class CreatorNameTest {

  private static Authentication tokenWith(String claim, String value) {
    Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").claim(claim, value).build();
    return new JwtAuthenticationToken(jwt);
  }

  @Test
  void usesTheUniqueNameClaim() {
    assertThat(CreatorName.of(tokenWith("unique_name", "alice"))).isEqualTo("alice");
  }

  @Test
  void prefersUniqueNameOverName() {
    Jwt jwt =
        Jwt.withTokenValue("t")
            .header("alg", "HS256")
            .claim("name", "Alice A.")
            .claim("unique_name", "alice")
            .build();

    assertThat(CreatorName.of(new JwtAuthenticationToken(jwt))).isEqualTo("alice");
  }

  @Test
  void keepsAPresentButEmptyUniqueName() {
    assertThat(CreatorName.of(tokenWith("unique_name", ""))).isEmpty();
  }

  @ParameterizedTest(name = "claim {0} does not provide a name")
  @ValueSource(
      strings = {
        "name",
        "sub",
        "preferred_username",
        "http://schemas.xmlsoap.org/ws/2005/05/identity/claims/name"
      })
  void ignoresEveryOtherClaim(String claim) {
    assertThat(CreatorName.of(tokenWith(claim, "alice"))).isEqualTo("System");
  }

  @Test
  void usesSystemForAnAnonymousCaller() {
    Authentication anonymous =
        new AnonymousAuthenticationToken(
            "key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS"));

    assertThat(CreatorName.of(anonymous)).isEqualTo("System");
  }

  @Test
  void usesSystemWithoutAuthentication() {
    assertThat(CreatorName.of(null)).isEqualTo("System");
  }

  @Test
  void usesSystemForAnAuthenticationThatIsNotAToken() {
    assertThat(CreatorName.of(new UsernamePasswordAuthenticationToken("bob", "n/a")))
        .isEqualTo("System");
  }
}
