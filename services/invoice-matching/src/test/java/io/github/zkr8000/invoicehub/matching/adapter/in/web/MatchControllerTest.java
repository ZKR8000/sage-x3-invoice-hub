package io.github.zkr8000.invoicehub.matching.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.zkr8000.invoicehub.matching.application.MatchNotFoundException;
import io.github.zkr8000.invoicehub.matching.application.port.in.DecideDisputeUseCase;
import io.github.zkr8000.invoicehub.matching.application.port.in.FindMatchUseCase;
import io.github.zkr8000.invoicehub.matching.domain.BuyerDecision;
import io.github.zkr8000.invoicehub.matching.domain.IllegalTransitionException;
import io.github.zkr8000.invoicehub.matching.domain.InvoiceMatch;
import io.github.zkr8000.invoicehub.matching.domain.MatchOutcome;
import io.github.zkr8000.invoicehub.matching.domain.SupplierInvoice;
import io.github.zkr8000.invoicehub.web.ServiceWebAutoConfiguration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MatchController.class)
@Import(ServiceWebAutoConfiguration.class)
class MatchControllerTest {

  private static final UUID ID = UUID.fromString("0b6f9a4e-2d0e-4c55-8f3b-1c9a7e5d2f41");

  @Autowired private MockMvc mvc;

  @MockitoBean private FindMatchUseCase findMatch;
  @MockitoBean private DecideDisputeUseCase decideDispute;
  @MockitoBean private JwtDecoder jwtDecoder;

  @Test
  void returnsTheMatchOfAnInvoice() throws Exception {
    when(findMatch.find(ID)).thenReturn(matched());

    mvc.perform(get("/api/v1/matches/{id}", ID).with(jwt().authorities(role("AP_CLERK"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("MATCHED"))
        .andExpect(jsonPath("$.supplierCode").value("F0001"));
  }

  @Test
  void passesTheBuyerCodeOfTheTokenToTheDecision() throws Exception {
    when(decideDispute.decide(eq(ID), eq(BuyerDecision.ACCEPT), any(), eq("ok")))
        .thenReturn(matched());

    mvc.perform(
            post("/api/v1/matches/{id}/decision", ID)
                .with(
                    jwt()
                        .jwt(j ->
                            j.claim("preferred_username", "c.fabre").claim("buyer_code", "ACH01"))
                        .authorities(role("BUYER")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"decision\":\"ACCEPT\",\"comment\":\"ok\"}"))
        .andExpect(status().isOk());

    verify(decideDispute)
        .decide(
            ID,
            BuyerDecision.ACCEPT,
            new DecideDisputeUseCase.Actor("c.fabre", "ACH01", false),
            "ok");
  }

  @Test
  void accountsPayableCannotDecide() throws Exception {
    mvc.perform(
            post("/api/v1/matches/{id}/decision", ID)
                .with(jwt().authorities(role("AP_CLERK")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"decision\":\"ACCEPT\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void refusesADecisionWithoutAChoice() throws Exception {
    mvc.perform(
            post("/api/v1/matches/{id}/decision", ID)
                .with(jwt().authorities(role("BUYER")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"comment\":\"?\"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void mapsDomainRefusalsToProblems() throws Exception {
    when(findMatch.find(ID)).thenThrow(new MatchNotFoundException(ID));
    when(decideDispute.decide(eq(ID), any(), any(), any()))
        .thenThrow(new IllegalTransitionException("Only a disputed invoice can be decided"));

    mvc.perform(get("/api/v1/matches/{id}", ID).with(jwt().authorities(role("BUYER"))))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.type").value("/problems/match-not-found"));
    mvc.perform(
            post("/api/v1/matches/{id}/decision", ID)
                .with(jwt().authorities(role("ADMIN")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"decision\":\"REJECT\"}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.type").value("/problems/illegal-transition"));
  }

  private static SimpleGrantedAuthority role(String role) {
    return new SimpleGrantedAuthority("ROLE_" + role);
  }

  private static InvoiceMatch matched() {
    return InvoiceMatch.of(
        new SupplierInvoice(ID, "123456782", "FA-2026-0042", List.of()),
        new MatchOutcome(List.of(), List.of(), "F0001", "ACH01"),
        Instant.parse("2026-12-16T10:00:00Z"));
  }
}
