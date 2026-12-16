package io.github.zkr8000.invoicehub.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.zkr8000.invoicehub.messaging.CorrelationId;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** The defaults every service gets: what is open, what needs a token, how roles are read. */
@WebMvcTest(ServiceWebAutoConfigurationTest.SampleController.class)
@Import({ServiceWebAutoConfiguration.class, ServiceWebAutoConfigurationTest.SampleController.class})
class ServiceWebAutoConfigurationTest {

  @Autowired private MockMvc mvc;
  @Autowired private JwtAuthenticationConverter converter;
  @MockitoBean private JwtDecoder jwtDecoder;

  @Test
  void everyEndpointNeedsAToken() throws Exception {
    mvc.perform(get("/sample")).andExpect(status().isUnauthorized());
    mvc.perform(get("/sample").with(jwt()))
        .andExpect(status().isOk())
        .andExpect(header().exists(CorrelationId.HEADER));
  }

  @Test
  void rolesAreCheckedOnTheMethod() throws Exception {
    mvc.perform(get("/admin").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BUYER"))))
        .andExpect(status().isForbidden());
    mvc.perform(get("/admin").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
        .andExpect(status().isOk());
  }

  @Test
  void theApiDocumentationNeedsNoToken() throws Exception {
    // 404 and not 401: the path is open; springdoc itself is not part of this slice.
    mvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
  }

  @Test
  void aKeycloakTokenBecomesItsUserNameAndRealmRoles() {
    Jwt token =
        Jwt.withTokenValue("t")
            .header("alg", "RS256")
            .subject("5f1c0f7e")
            .claim("preferred_username", "c.fabre")
            .claim("realm_access", Map.of("roles", List.of("BUYER")))
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(60))
            .build();

    Authentication authentication = converter.convert(token);

    assertThat(authentication.getName()).isEqualTo("c.fabre");
    assertThat(authentication.getAuthorities())
        .extracting(GrantedAuthority::getAuthority)
        .contains("ROLE_BUYER");
  }

  @RestController
  static class SampleController {

    @GetMapping("/sample")
    String sample() {
      return "ok";
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    String admin() {
      return "ok";
    }
  }
}
