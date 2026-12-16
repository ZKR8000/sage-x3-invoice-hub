package io.github.zkr8000.invoicehub.x3connector.adapter.out.x3;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.zkr8000.invoicehub.contracts.PurchaseOrderView;
import io.github.zkr8000.invoicehub.x3connector.application.X3RejectedException;
import io.github.zkr8000.invoicehub.x3connector.application.X3UnavailableException;
import io.github.zkr8000.invoicehub.x3connector.application.port.out.SageX3Gateway;
import io.github.zkr8000.invoicehub.x3connector.domain.PurchaseInvoiceDraft;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Anti-corruption layer over the REST API of one Sage X3 folder (ADR 4): Sage X3 field codes and
 * error bodies stop here.
 *
 * <p>Every call goes through one circuit breaker, so a Sage X3 outage makes calls fail fast instead
 * of holding Kafka consumers and database transactions. Reads are retried briefly; the creation is
 * not, because the caller looks for an existing document before creating one.
 */
public class SageX3RestGateway implements SageX3Gateway {

  private static final String FOLDER_PATH = "/api1/x3/erp/{folder}";
  private static final ParameterizedTypeReference<X3Resources.Page<X3Resources.CreatedDocument>>
      INVOICE_PAGE = new ParameterizedTypeReference<>() {};

  private final RestClient restClient;
  private final String folder;
  private final CircuitBreaker circuitBreaker;
  private final RetryTemplate readRetry;

  public SageX3RestGateway(
      RestClient restClient,
      String folder,
      CircuitBreaker circuitBreaker,
      RetryTemplate readRetry) {
    this.restClient = restClient;
    this.folder = folder;
    this.circuitBreaker = circuitBreaker;
    this.readRetry = readRetry;
  }

  /**
   * HTTP/1.1 client for Sage X3 with the given connect and read timeout. Its own automatic retries
   * are off: retries are decided here, once, with the circuit breaker in view.
   */
  public static ClientHttpRequestFactory requestFactory(Duration timeout) {
    return ClientHttpRequestFactoryBuilder.httpComponents()
        .withHttpClientCustomizer(HttpClientBuilder::disableAutomaticRetries)
        .build(HttpClientSettings.defaults().withTimeouts(timeout, timeout));
  }

  @Override
  public Optional<PurchaseOrderView> findPurchaseOrder(String orderNumber) {
    return read(() -> {
      Optional<X3Resources.PurchaseOrder> order =
          get(
              FOLDER_PATH + "/PORDER('{number}')",
              X3Resources.PurchaseOrder.class,
              folder,
              orderNumber);
      return order.map(this::toView);
    });
  }

  @Override
  public Optional<String> findPurchaseInvoice(String supplierCode, String supplierInvoiceNumber) {
    String where =
        "BPR eq " + literal(supplierCode) + " and BPRVCR eq " + literal(supplierInvoiceNumber);
    return read(() -> {
      X3Resources.Page<X3Resources.CreatedDocument> page =
          guarded(() ->
              restClient
                  .get()
                  .uri(FOLDER_PATH + "/PINVOICE?where={where}", folder, where)
                  .accept(MediaType.APPLICATION_JSON)
                  .retrieve()
                  .body(INVOICE_PAGE));
      List<X3Resources.CreatedDocument> found =
          page == null || page.resources() == null ? List.of() : page.resources();
      return found.stream().map(X3Resources.CreatedDocument::number).findFirst();
    });
  }

  @Override
  public String createPurchaseInvoice(PurchaseInvoiceDraft draft) {
    X3Resources.PurchaseInvoice body = toX3(draft);
    X3Resources.CreatedDocument created =
        breaker(() ->
            guarded(() ->
                restClient
                    .post()
                    .uri(FOLDER_PATH + "/PINVOICE", folder)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(X3Resources.CreatedDocument.class)));
    if (created == null || created.number() == null) {
      throw new X3UnavailableException(
          "Sage X3 created the invoice without returning its number", null);
    }
    return created.number();
  }

  private PurchaseOrderView toView(X3Resources.PurchaseOrder order) {
    String siren =
        get(
                FOLDER_PATH + "/BPSUPPLIER('{code}')",
                X3Resources.Supplier.class,
                folder,
                order.supplierCode())
            .map(X3Resources.Supplier::siren)
            .orElse(null);
    return new PurchaseOrderView(
        order.number(),
        siren,
        order.supplierCode(),
        order.buyerCode(),
        order.currency(),
        order.lines().stream()
            .map(l ->
                new PurchaseOrderView.Line(
                    l.lineNumber(),
                    l.itemCode(),
                    l.netPrice(),
                    l.orderedQuantity(),
                    l.receivedQuantity(),
                    l.invoicedQuantity()))
            .toList());
  }

  private static X3Resources.PurchaseInvoice toX3(PurchaseInvoiceDraft draft) {
    return new X3Resources.PurchaseInvoice(
        draft.supplierCode(),
        draft.supplierInvoiceNumber(),
        draft.invoiceDate(),
        draft.dueDate(),
        draft.currency(),
        draft.totalExclVat(),
        draft.totalInclVat(),
        draft.lines().stream()
            .map(l ->
                new X3Resources.PurchaseInvoiceLine(
                    l.itemCode(),
                    l.quantity(),
                    l.unitNetPrice(),
                    l.taxCode(),
                    l.orderNumber(),
                    l.orderLineNumber()))
            .toList());
  }

  /** GET of one resource; a 404 is an empty result, not an error. */
  private <T> Optional<T> get(String uri, Class<T> type, Object... variables) {
    try {
      return Optional.ofNullable(
          guarded(() ->
              restClient
                  .get()
                  .uri(uri, variables)
                  .accept(MediaType.APPLICATION_JSON)
                  .retrieve()
                  .body(type)));
    } catch (X3RejectedException e) {
      if (e.getCause() instanceof HttpClientErrorException.NotFound) {
        return Optional.empty();
      }
      throw e;
    }
  }

  private <T> T read(Supplier<T> call) {
    try {
      return readRetry.execute(() -> breaker(call));
    } catch (RetryException e) {
      if (e.getCause() instanceof RuntimeException runtime) {
        throw runtime;
      }
      throw new X3UnavailableException("Sage X3 read failed", e);
    }
  }

  private <T> T breaker(Supplier<T> call) {
    try {
      return circuitBreaker.executeSupplier(call);
    } catch (CallNotPermittedException e) {
      throw new X3UnavailableException("Sage X3 circuit breaker is open", e);
    }
  }

  /** Translates transport and HTTP failures into the two outcomes the application knows. */
  private static <T> T guarded(Supplier<T> call) {
    try {
      return call.get();
    } catch (ResourceAccessException e) {
      throw new X3UnavailableException("Sage X3 did not answer: " + e.getMessage(), e);
    } catch (HttpServerErrorException e) {
      throw new X3UnavailableException("Sage X3 answered " + e.getStatusCode(), e);
    } catch (HttpClientErrorException e) {
      if (e.getStatusCode() == HttpStatus.UNAUTHORIZED
          || e.getStatusCode() == HttpStatus.FORBIDDEN) {
        throw new X3UnavailableException(
            "Sage X3 refused the service account (" + e.getStatusCode() + ")", e);
      }
      if (e.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS) {
        throw new X3UnavailableException("Sage X3 asked to slow down", e);
      }
      var rejected = new X3RejectedException(messageOf(e));
      rejected.initCause(e);
      throw rejected;
    }
  }

  private static String messageOf(RestClientResponseException e) {
    try {
      X3Resources.Diagnoses diagnoses = e.getResponseBodyAs(X3Resources.Diagnoses.class);
      if (diagnoses != null && diagnoses.diagnoses() != null && !diagnoses.diagnoses().isEmpty()) {
        return diagnoses.diagnoses().stream()
            .map(X3Resources.Diagnosis::message)
            .collect(Collectors.joining(" | "));
      }
    } catch (RuntimeException unreadable) {
      // the body is not a diagnosis list; fall back to the status line
    }
    return e.getStatusCode() + " " + e.getStatusText();
  }

  /** A string literal of the Sage X3 query language, quotes doubled. */
  private static String literal(String value) {
    return "'" + value.replace("'", "''") + "'";
  }
}
