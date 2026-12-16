package io.github.zkr8000.invoicehub.matching.adapter.in.web;

import io.github.zkr8000.invoicehub.matching.application.port.in.DecideDisputeUseCase;
import io.github.zkr8000.invoicehub.matching.application.port.in.FindMatchUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/matches")
@Tag(name = "Matches", description = "Three-way match results and dispute decisions")
class MatchController {

  /** Keycloak user attribute mapped into the token: the Sage X3 buyer code of the user. */
  static final String BUYER_CODE_CLAIM = "buyer_code";

  static final String USERNAME_CLAIM = "preferred_username";

  private final FindMatchUseCase findMatch;
  private final DecideDisputeUseCase decideDispute;

  MatchController(FindMatchUseCase findMatch, DecideDisputeUseCase decideDispute) {
    this.findMatch = findMatch;
    this.decideDispute = decideDispute;
  }

  @GetMapping("/{invoiceId}")
  @PreAuthorize("hasAnyRole('AP_CLERK', 'BUYER', 'ADMIN')")
  @Operation(summary = "Read the match of an invoice")
  MatchResponse get(@PathVariable UUID invoiceId) {
    return MatchResponse.from(findMatch.find(invoiceId));
  }

  @PostMapping("/{invoiceId}/decision")
  @PreAuthorize("hasAnyRole('BUYER', 'ADMIN')")
  @Operation(summary = "Accept or reject a disputed invoice (buyer of the order or administrator)")
  MatchResponse decide(
      @PathVariable UUID invoiceId,
      @Valid @RequestBody DecisionRequest request,
      JwtAuthenticationToken authentication) {
    var actor =
        new DecideDisputeUseCase.Actor(
            username(authentication),
            authentication.getToken().getClaimAsString(BUYER_CODE_CLAIM),
            authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals));
    return MatchResponse.from(
        decideDispute.decide(invoiceId, request.decision(), actor, request.comment()));
  }

  private static String username(JwtAuthenticationToken authentication) {
    String username = authentication.getToken().getClaimAsString(USERNAME_CLAIM);
    return username != null ? username : authentication.getName();
  }
}
