package io.github.zkr8000.invoicehub.x3connector.config;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.zkr8000.invoicehub.messaging.OutboxWriter;
import io.github.zkr8000.invoicehub.x3connector.adapter.out.messaging.OutboxPostingEventPublisher;
import io.github.zkr8000.invoicehub.x3connector.adapter.out.x3.SageX3RestGateway;
import io.github.zkr8000.invoicehub.x3connector.application.PostingService;
import io.github.zkr8000.invoicehub.x3connector.application.X3UnavailableException;
import io.github.zkr8000.invoicehub.x3connector.application.port.out.PostingEventPublisher;
import io.github.zkr8000.invoicehub.x3connector.application.port.out.PostingRepository;
import io.github.zkr8000.invoicehub.x3connector.application.port.out.SageX3Gateway;
import io.github.zkr8000.invoicehub.x3connector.domain.TaxCodeTable;
import java.time.Clock;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(X3Properties.class)
class ConnectorConfiguration {

  private static final Logger log = LoggerFactory.getLogger(ConnectorConfiguration.class);

  @Bean
  CircuitBreaker sageX3CircuitBreaker(X3Properties properties) {
    var settings = properties.circuitBreaker();
    var breaker =
        CircuitBreaker.of(
            "sage-x3",
            CircuitBreakerConfig.custom()
                .failureRateThreshold(settings.failureRateThreshold())
                .slidingWindowSize(settings.slidingWindowSize())
                .minimumNumberOfCalls(settings.slidingWindowSize())
                .waitDurationInOpenState(settings.waitInOpenState())
                .permittedNumberOfCallsInHalfOpenState(2)
                .recordExceptions(X3UnavailableException.class)
                .build());
    breaker
        .getEventPublisher()
        .onStateTransition(
            event -> log.warn("Sage X3 circuit breaker {}", event.getStateTransition()));
    return breaker;
  }

  /** Two quick retries on reads, never while the circuit is open. */
  @Bean
  RetryTemplate sageX3ReadRetry() {
    return new RetryTemplate(
        RetryPolicy.builder()
            .maxRetries(2)
            .delay(Duration.ofMillis(200))
            .multiplier(2)
            .predicate(e ->
                e instanceof X3UnavailableException
                    && !(e.getCause() instanceof CallNotPermittedException))
            .build());
  }

  @Bean
  SageX3Gateway sageX3Gateway(
      RestClient.Builder builder,
      X3Properties properties,
      CircuitBreaker sageX3CircuitBreaker,
      RetryTemplate sageX3ReadRetry) {
    RestClient restClient =
        builder
            .baseUrl(properties.baseUrl().toString())
            .requestFactory(SageX3RestGateway.requestFactory(properties.timeout()))
            .defaultHeaders(h -> h.setBasicAuth(properties.username(), properties.password()))
            .build();
    return new SageX3RestGateway(
        restClient, properties.folder(), sageX3CircuitBreaker, sageX3ReadRetry);
  }

  @Bean
  PostingEventPublisher postingEventPublisher(OutboxWriter outbox, Clock clock) {
    return new OutboxPostingEventPublisher(outbox, clock);
  }

  @Bean
  PostingService postingService(
      SageX3Gateway sageX3,
      PostingRepository postings,
      PostingEventPublisher publisher,
      X3Properties properties,
      Clock clock) {
    return new PostingService(
        sageX3, postings, publisher, new TaxCodeTable(properties.taxCodes()), clock);
  }
}
