package io.github.zkr8000.invoicehub.x3connector.adapter.in.web;

import static io.github.zkr8000.invoicehub.x3connector.X3ConnectorFixtures.resource;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.zkr8000.invoicehub.contracts.PurchaseOrderView;
import io.github.zkr8000.invoicehub.web.ServiceWebAutoConfiguration;
import io.github.zkr8000.invoicehub.x3connector.application.PostingNotFoundException;
import io.github.zkr8000.invoicehub.x3connector.application.PurchaseOrderNotFoundException;
import io.github.zkr8000.invoicehub.x3connector.application.X3UnavailableException;
import io.github.zkr8000.invoicehub.x3connector.application.port.in.FindPostingUseCase;
import io.github.zkr8000.invoicehub.x3connector.application.port.in.FindPurchaseOrderUseCase;
import io.github.zkr8000.invoicehub.x3connector.domain.Posting;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({PurchaseOrderController.class, PostingController.class})
@Import(ServiceWebAutoConfiguration.class)
class X3ConnectorApiTest {

  private static final UUID ID = UUID.fromString("0b6f9a4e-2d0e-4c55-8f3b-1c9a7e5d2f41");

  @Autowired private MockMvc mvc;

  @MockitoBean private FindPurchaseOrderUseCase findPurchaseOrder;
  @MockitoBean private FindPostingUseCase findPosting;
  @MockitoBean private JwtDecoder jwtDecoder;

  /** Provider side of the contract invoice-matching is tested against. */
  @Test
  void servesAPurchaseOrderExactlyAsTheSharedContractExample() throws Exception {
    when(findPurchaseOrder.find("CF26000123")).thenReturn(order());

    mvc.perform(
            get("/internal/v1/purchase-orders/CF26000123").with(jwt().authorities(role("SERVICE"))))
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    resource("contracts/http/purchase-order-CF26000123.json"),
                    JsonCompareMode.STRICT));
  }

  @Test
  void purchaseOrdersAreForServicesOnly() throws Exception {
    mvc.perform(
            get("/internal/v1/purchase-orders/CF26000123")
                .with(jwt().authorities(role("AP_CLERK"))))
        .andExpect(status().isForbidden());
    mvc.perform(get("/internal/v1/purchase-orders/CF26000123"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void refusesAMalformedOrderNumber() throws Exception {
    mvc.perform(
            get("/internal/v1/purchase-orders/CF 1;drop").with(jwt().authorities(role("SERVICE"))))
        .andExpect(status().isBadRequest());
  }

  @Test
  void anOutageAsksTheCallerToComeBackLater() throws Exception {
    when(findPurchaseOrder.find("CF26000123")).thenThrow(new X3UnavailableException("down", null));
    when(findPurchaseOrder.find("CF00000000"))
        .thenThrow(new PurchaseOrderNotFoundException("CF00000000"));

    mvc.perform(
            get("/internal/v1/purchase-orders/CF26000123").with(jwt().authorities(role("SERVICE"))))
        .andExpect(status().isServiceUnavailable())
        .andExpect(header().string("Retry-After", "30"))
        .andExpect(jsonPath("$.type").value("/problems/sage-x3-unavailable"));
    mvc.perform(
            get("/internal/v1/purchase-orders/CF00000000").with(jwt().authorities(role("SERVICE"))))
        .andExpect(status().isNotFound());
  }

  @Test
  void showsTheSageX3OutcomeOfAnInvoice() throws Exception {
    when(findPosting.find(ID))
        .thenReturn(
            Posting.posted(
                ID,
                "123456782",
                "FA-2026-0042",
                "F0001",
                "ACH01",
                "FAF2612-000001",
                Instant.parse("2026-12-16T10:00:00Z")));

    mvc.perform(get("/api/v1/postings/{id}", ID).with(jwt().authorities(role("AP_CLERK"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("POSTED"))
        .andExpect(jsonPath("$.x3DocumentNumber").value("FAF2612-000001"));
  }

  @Test
  void anInvoiceNotYetHandedOverIsNotFound() throws Exception {
    when(findPosting.find(ID)).thenThrow(new PostingNotFoundException(ID));

    mvc.perform(get("/api/v1/postings/{id}", ID).with(jwt().authorities(role("ADMIN"))))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.type").value("/problems/posting-not-found"));
  }

  private static SimpleGrantedAuthority role(String role) {
    return new SimpleGrantedAuthority("ROLE_" + role);
  }

  private static PurchaseOrderView order() {
    return new PurchaseOrderView(
        "CF26000123",
        "123456782",
        "F0001",
        "ACH01",
        "EUR",
        List.of(
            new PurchaseOrderView.Line(
                1000,
                "EMB-0001",
                new BigDecimal("1.25"),
                new BigDecimal("100"),
                new BigDecimal("100"),
                new BigDecimal("0")),
            new PurchaseOrderView.Line(
                2000,
                "ETQ-0003",
                new BigDecimal("0.035"),
                new BigDecimal("2000"),
                new BigDecimal("2000"),
                new BigDecimal("0"))));
  }
}
