package io.github.zkr8000.invoicehub.intake.adapter.in.web;

import static io.github.zkr8000.invoicehub.intake.InvoiceFixtures.validContent;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.zkr8000.invoicehub.intake.application.DuplicateInvoiceException;
import io.github.zkr8000.invoicehub.intake.application.InvoiceNotFoundException;
import io.github.zkr8000.invoicehub.intake.application.UnreadableInvoiceException;
import io.github.zkr8000.invoicehub.intake.application.port.in.FindInvoiceUseCase;
import io.github.zkr8000.invoicehub.intake.application.port.in.ReceiveInvoiceUseCase;
import io.github.zkr8000.invoicehub.intake.domain.Invoice;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceId;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceStatus;
import io.github.zkr8000.invoicehub.intake.domain.ValidationError;
import io.github.zkr8000.invoicehub.web.ServiceWebAutoConfiguration;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(InvoiceController.class)
@Import(ServiceWebAutoConfiguration.class)
class InvoiceControllerTest {

  private static final byte[] XML = "<Invoice/>".getBytes(StandardCharsets.UTF_8);

  @Autowired private MockMvc mvc;

  @MockitoBean private ReceiveInvoiceUseCase receiveInvoice;
  @MockitoBean private FindInvoiceUseCase findInvoice;
  @MockitoBean private JwtDecoder jwtDecoder;

  @Test
  void acceptsAConsistentInvoiceAndGivesItsLocation() throws Exception {
    Invoice invoice = invoice(InvoiceStatus.RECEIVED, List.of());
    when(receiveInvoice.receive(any())).thenReturn(invoice);

    mvc.perform(
            post("/api/v1/invoices")
                .with(as("AP_CLERK"))
                .contentType(MediaType.APPLICATION_XML)
                .content(XML))
        .andExpect(status().isAccepted())
        .andExpect(header().string("Location", endsWith("/api/v1/invoices/" + invoice.id())))
        .andExpect(jsonPath("$.status").value("RECEIVED"))
        .andExpect(jsonPath("$.invoiceNumber").value("FA-2026-0042"))
        .andExpect(jsonPath("$.totalInclVat").value(234.00));
  }

  @Test
  void answersUnprocessableWithTheReasonsForARejectedInvoice() throws Exception {
    var reason = new ValidationError("VAT_MISMATCH", "totalVat", "VAT computed by rate is 39.00");
    Invoice invoice = invoice(InvoiceStatus.REJECTED, List.of(reason));
    when(receiveInvoice.receive(any())).thenReturn(invoice);

    mvc.perform(
            post("/api/v1/invoices")
                .with(as("AP_CLERK"))
                .contentType(MediaType.APPLICATION_XML)
                .content(XML))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.type").value("/problems/rejected-invoice"))
        .andExpect(jsonPath("$.invoiceId").value(invoice.id().toString()))
        .andExpect(jsonPath("$.errors[0].code").value("VAT_MISMATCH"));
  }

  @Test
  void answersConflictForADuplicate() throws Exception {
    when(receiveInvoice.receive(any()))
        .thenThrow(new DuplicateInvoiceException("123456782", "FA-2026-0042"));

    mvc.perform(
            post("/api/v1/invoices")
                .with(as("AP_CLERK"))
                .contentType(MediaType.APPLICATION_XML)
                .content(XML))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.type").value("/problems/duplicate-invoice"))
        .andExpect(jsonPath("$.invoiceNumber").value("FA-2026-0042"));
  }

  @Test
  void answersBadRequestForAnUnreadableDocument() throws Exception {
    when(receiveInvoice.receive(any())).thenThrow(new UnreadableInvoiceException("Malformed XML"));

    mvc.perform(
            post("/api/v1/invoices")
                .with(as("AP_CLERK"))
                .contentType(MediaType.APPLICATION_XML)
                .content(XML))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.type").value("/problems/unreadable-invoice"));
  }

  @Test
  void letsOnlyAccountsPayableSubmitInvoices() throws Exception {
    mvc.perform(
            post("/api/v1/invoices")
                .with(as("BUYER"))
                .contentType(MediaType.APPLICATION_XML)
                .content(XML))
        .andExpect(status().isForbidden());
  }

  @Test
  void refusesAnonymousCalls() throws Exception {
    mvc.perform(post("/api/v1/invoices").contentType(MediaType.APPLICATION_XML).content(XML))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void letsABuyerReadAnInvoiceAndAnswersNotFoundForAnUnknownOne() throws Exception {
    Invoice invoice = invoice(InvoiceStatus.RECEIVED, List.of());
    when(findInvoice.find(invoice.id())).thenReturn(invoice);
    InvoiceId unknown = InvoiceId.newId();
    when(findInvoice.find(unknown)).thenThrow(new InvoiceNotFoundException(unknown));

    mvc.perform(get("/api/v1/invoices/{id}", invoice.id().value()).with(as("BUYER")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.lineCount").value(2));
    mvc.perform(get("/api/v1/invoices/{id}", unknown.value()).with(as("BUYER")))
        .andExpect(status().isNotFound());
  }

  private static RequestPostProcessor as(String role) {
    return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
  }

  private static Invoice invoice(InvoiceStatus status, List<ValidationError> reasons) {
    return Invoice.restore(
        InvoiceId.newId(), validContent(), status, reasons, Instant.parse("2026-12-16T09:00:00Z"));
  }
}
