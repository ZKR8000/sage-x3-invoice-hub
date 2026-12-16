package io.github.zkr8000.invoicehub.simulator;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.List;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * HTTP Basic on the folder API, then injected faults. Neither applies to /simulator or /actuator.
 */
@Configuration(proxyBeanMethods = false)
class SimulatorFilters {

  private static final String FOLDER_API = "/api1/*";

  @Bean
  FilterRegistrationBean<OncePerRequestFilter> basicAuthentication(
      SimulatorProperties properties, JsonMapper json) {
    byte[] expected =
        ("Basic "
                + Base64.getEncoder()
                    .encodeToString(
                        (properties.username() + ":" + properties.password())
                            .getBytes(StandardCharsets.UTF_8)))
            .getBytes(StandardCharsets.UTF_8);
    var filter =
        new OncePerRequestFilter() {
          @Override
          protected void doFilterInternal(
              HttpServletRequest request, HttpServletResponse response, FilterChain chain)
              throws ServletException, IOException {
            String header = request.getHeader(HttpHeaders.AUTHORIZATION);
            byte[] given = header == null ? new byte[0] : header.getBytes(StandardCharsets.UTF_8);
            if (!MessageDigest.isEqual(expected, given)) {
              response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"Sage X3 simulator\"");
              write(response, 401, json, "Utilisateur ou mot de passe incorrect");
              return;
            }
            chain.doFilter(request, response);
          }
        };
    var registration = new FilterRegistrationBean<OncePerRequestFilter>(filter);
    registration.addUrlPatterns(FOLDER_API);
    registration.setOrder(1);
    return registration;
  }

  @Bean
  FilterRegistrationBean<OncePerRequestFilter> faultInjection(Chaos chaos, JsonMapper json) {
    var filter =
        new OncePerRequestFilter() {
          @Override
          protected void doFilterInternal(
              HttpServletRequest request, HttpServletResponse response, FilterChain chain)
              throws ServletException, IOException {
            long latency = chaos.settings().latencyMs();
            if (latency > 0) {
              try {
                Thread.sleep(latency);
              } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
              }
            }
            if (chaos.shouldFail()) {
              write(response, 503, json, "Serveur Sage X3 indisponible (panne simulée)");
              return;
            }
            chain.doFilter(request, response);
          }
        };
    var registration = new FilterRegistrationBean<OncePerRequestFilter>(filter);
    registration.addUrlPatterns(FOLDER_API);
    registration.setOrder(2);
    return registration;
  }

  private static void write(
      HttpServletResponse response, int status, JsonMapper json, String message)
      throws IOException {
    response.setStatus(status);
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    response.getWriter().write(json.writeValueAsString(X3Error.body(List.of(message))));
  }
}
