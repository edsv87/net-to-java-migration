package com.example.aitoolkit.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.proc.JWSKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.List;
import java.util.Set;
import javax.crypto.spec.SecretKeySpec;

/**
 * Chooses the signing key for a token from its {@code alg} header, as the .NET handler does with a
 * symmetric key: the HMAC family is accepted and every other algorithm (including none) is not. The
 * key is the UTF-8 bytes of the secret.
 *
 * <p>A key shorter than the hash of the algorithm is refused by the Nimbus verifier itself: HS256
 * needs 32 bytes (the boundary decided by a human), HS384 needs 48 and HS512 needs 64 (inferred;
 * observed: HS512 fails with 48 bytes and works with 96). The tests pin every boundary, so a
 * library change cannot move it unnoticed.
 */
final class HmacKeySelector implements JWSKeySelector<SecurityContext> {

  private static final Set<JWSAlgorithm> HMAC_FAMILY =
      Set.of(JWSAlgorithm.HS256, JWSAlgorithm.HS384, JWSAlgorithm.HS512);

  private final byte[] key;

  HmacKeySelector(String secret) {
    this.key = secret.getBytes(StandardCharsets.UTF_8);
  }

  @Override
  public List<? extends Key> selectJWSKeys(JWSHeader header, SecurityContext context) {
    JWSAlgorithm algorithm = header.getAlgorithm();
    return HMAC_FAMILY.contains(algorithm)
        ? List.of(new SecretKeySpec(key, algorithm.getName()))
        : List.of();
  }
}
