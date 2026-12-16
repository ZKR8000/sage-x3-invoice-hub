package io.github.zkr8000.invoicehub.matching.config;

import io.github.zkr8000.invoicehub.kernel.Percentage;
import io.github.zkr8000.invoicehub.matching.adapter.out.messaging.OutboxMatchEventPublisher;
import io.github.zkr8000.invoicehub.matching.adapter.out.x3connector.X3ConnectorPurchaseOrderClient;
import io.github.zkr8000.invoicehub.matching.application.InvoiceMatchingService;
import io.github.zkr8000.invoicehub.matching.application.port.out.InvoiceMatchRepository;
import io.github.zkr8000.invoicehub.matching.application.port.out.MatchEventPublisher;
import io.github.zkr8000.invoicehub.matching.application.port.out.PurchaseOrderProvider;
import io.github.zkr8000.invoicehub.matching.domain.MatchingPolicy;
import io.github.zkr8000.invoicehub.matching.domain.ThreeWayMatcher;
import io.github.zkr8000.invoicehub.messaging.OutboxWriter;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.client.OAuth2ClientHttpRequestInterceptor;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(MatchingProperties.class)
class MatchingConfiguration {

  /** Client registration used to call x3-connector with the client credentials flow. */
  static final String X3_CONNECTOR_CLIENT = "x3-connector";

  @Bean
  ThreeWayMatcher threeWayMatcher(MatchingProperties properties) {
    return new ThreeWayMatcher(
        new MatchingPolicy(new Percentage(properties.priceTolerancePercent())));
  }

  @Bean
  MatchEventPublisher matchEventPublisher(OutboxWriter outbox, Clock clock) {
    return new OutboxMatchEventPublisher(outbox, clock);
  }

  /**
   * Works outside an HTTP request (calls are made from Kafka listener threads), unlike the default
   * request-bound manager.
   */
  @Bean
  OAuth2AuthorizedClientManager serviceAuthorizedClientManager(
      ClientRegistrationRepository registrations, OAuth2AuthorizedClientService clients) {
    var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, clients);
    manager.setAuthorizedClientProvider(
        OAuth2AuthorizedClientProviderBuilder.builder().clientCredentials().build());
    return manager;
  }

  @Bean
  PurchaseOrderProvider purchaseOrderProvider(
      RestClient.Builder builder,
      MatchingProperties properties,
      OAuth2AuthorizedClientManager authorizedClientManager) {
    var oauth2 = new OAuth2ClientHttpRequestInterceptor(authorizedClientManager);
    oauth2.setClientRegistrationIdResolver(request -> X3_CONNECTOR_CLIENT);
    var settings =
        HttpClientSettings.defaults()
            .withTimeouts(properties.x3ConnectorTimeout(), properties.x3ConnectorTimeout());
    RestClient restClient =
        builder
            .baseUrl(properties.x3ConnectorUrl().toString())
            .requestFactory(ClientHttpRequestFactoryBuilder.detect().build(settings))
            .requestInterceptor(oauth2)
            .build();
    return new X3ConnectorPurchaseOrderClient(restClient);
  }

  @Bean
  InvoiceMatchingService invoiceMatchingService(
      ThreeWayMatcher matcher,
      PurchaseOrderProvider purchaseOrders,
      InvoiceMatchRepository repository,
      MatchEventPublisher publisher,
      Clock clock) {
    return new InvoiceMatchingService(matcher, purchaseOrders, repository, publisher, clock);
  }
}
