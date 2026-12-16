package io.github.zkr8000.invoicehub.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

class KeycloakRealmRoleConverterTest {

  private final KeycloakRealmRoleConverter converter = new KeycloakRealmRoleConverter();

  @Test
  void mapsRealmRolesToRoleAuthorities() {
    var jwt = jwt(Map.of("realm_access", Map.of("roles", List.of("AP_CLERK", "BUYER"))));

    assertThat(converter.convert(jwt))
        .extracting(GrantedAuthority::getAuthority)
        .containsExactlyInAnyOrder("ROLE_AP_CLERK", "ROLE_BUYER");
  }

  @Test
  void givesNoAuthorityWithoutRealmRoles() {
    assertThat(converter.convert(jwt(Map.of("scope", "openid")))).isEmpty();
  }

  private static Jwt jwt(Map<String, Object> claims) {
    return Jwt.withTokenValue("token")
        .header("alg", "none")
        .claims(c -> c.putAll(claims))
        .issuedAt(Instant.now())
        .expiresAt(Instant.now().plusSeconds(60))
        .build();
  }
}
