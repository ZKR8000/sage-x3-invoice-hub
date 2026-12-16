package io.github.zkr8000.invoicehub.x3connector.adapter.in.web;

import io.github.zkr8000.invoicehub.x3connector.application.port.in.FindPostingUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/postings")
@Tag(name = "Postings", description = "What became of matched invoices in Sage X3")
class PostingController {

  private final FindPostingUseCase findPosting;

  PostingController(FindPostingUseCase findPosting) {
    this.findPosting = findPosting;
  }

  @GetMapping("/{invoiceId}")
  @PreAuthorize("hasAnyRole('AP_CLERK', 'ADMIN')")
  @Operation(summary = "Read the Sage X3 outcome of an invoice")
  PostingResponse get(@PathVariable UUID invoiceId) {
    return PostingResponse.of(findPosting.find(invoiceId));
  }
}
