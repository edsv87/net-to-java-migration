package com.example.aitoolkit.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * The name stored as the creator of a package. It is the {@code unique_name} claim of a token, and
 * only that claim (not {@code name}, {@code sub} or {@code preferred_username}). A claim that is
 * present but empty stays empty; no claim, no authentication or an anonymous caller give {@value
 * #DEFAULT}.
 */
public final class CreatorName {

  static final String DEFAULT = "System";
  private static final String CLAIM = "unique_name";

  private CreatorName() {}

  public static String of(Authentication authentication) {
    return authentication instanceof JwtAuthenticationToken token
            && token.getToken().hasClaim(CLAIM)
        ? token.getToken().getClaimAsString(CLAIM)
        : DEFAULT;
  }
}
