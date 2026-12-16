package io.github.zkr8000.invoicehub.gateway;

import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.uri;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.cloud.gateway.server.mvc.predicate.GatewayRequestPredicates.path;

import java.net.URI;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

/**
 * Public routes, one per service. Internal endpoints ({@code /internal/**}) have no route: they are
 * reached by services only, inside the network.
 */
@Configuration(proxyBeanMethods = false)
class Routes {

  @Bean
  RouterFunction<ServerResponse> invoiceHubRoutes(ServiceUris services) {
    return to("invoices", "/api/v1/invoices/**", services.intake())
        .and(to("invoices-root", "/api/v1/invoices", services.intake()))
        .and(to("matches", "/api/v1/matches/**", services.matching()))
        .and(to("postings", "/api/v1/postings/**", services.x3Connector()))
        .and(to("notifications", "/api/v1/notifications", services.notification()));
  }

  private static RouterFunction<ServerResponse> to(String id, String pattern, URI service) {
    return route(id).route(path(pattern), http()).before(uri(service)).build();
  }
}
