package io.github.zkr8000.invoicehub.intake.adapter.in.web;

import io.github.zkr8000.invoicehub.intake.application.port.in.FindInvoiceUseCase;
import io.github.zkr8000.invoicehub.intake.application.port.in.ReceiveInvoiceUseCase;
import io.github.zkr8000.invoicehub.intake.domain.Invoice;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/invoices")
@Tag(name = "Invoices", description = "Supplier invoices received by the hub")
class InvoiceController {

  private final ReceiveInvoiceUseCase receiveInvoice;
  private final FindInvoiceUseCase findInvoice;

  InvoiceController(ReceiveInvoiceUseCase receiveInvoice, FindInvoiceUseCase findInvoice) {
    this.receiveInvoice = receiveInvoice;
    this.findInvoice = findInvoice;
  }

  @PostMapping(consumes = {MediaType.APPLICATION_XML_VALUE, MediaType.TEXT_XML_VALUE})
  @PreAuthorize("hasAnyRole('AP_CLERK', 'ADMIN')")
  @Operation(summary = "Submit a UBL 2.1 invoice as the request body")
  @ApiResponse(responseCode = "202", description = "Received and handed over to matching")
  @ApiResponse(responseCode = "422", description = "Readable but inconsistent; stored as rejected")
  @ApiResponse(responseCode = "409", description = "Already received")
  @ApiResponse(responseCode = "400", description = "Not a readable UBL invoice")
  ResponseEntity<?> submitXml(@RequestBody byte[] document) {
    return respond(receiveInvoice.receive(document));
  }

  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @PreAuthorize("hasAnyRole('AP_CLERK', 'ADMIN')")
  @Operation(summary = "Upload a UBL 2.1 invoice file")
  ResponseEntity<?> submitFile(@RequestPart("file") MultipartFile file) throws IOException {
    return respond(receiveInvoice.receive(file.getBytes()));
  }

  @GetMapping("/{id}")
  @PreAuthorize("hasAnyRole('AP_CLERK', 'BUYER', 'ADMIN')")
  @Operation(summary = "Read an invoice and its status")
  InvoiceResponse get(@PathVariable UUID id) {
    return InvoiceResponse.from(findInvoice.find(new InvoiceId(id)));
  }

  private static ResponseEntity<?> respond(Invoice invoice) {
    URI location = URI.create("/api/v1/invoices/" + invoice.id());
    if (invoice.isReceived()) {
      return ResponseEntity.accepted().location(location).body(InvoiceResponse.from(invoice));
    }
    ProblemDetail problem =
        ProblemDetail.forStatusAndDetail(
            HttpStatus.UNPROCESSABLE_CONTENT,
            "The invoice is readable but inconsistent; it is stored as rejected");
    problem.setType(Problems.REJECTED_INVOICE);
    problem.setTitle("Invoice rejected");
    problem.setProperty("invoiceId", invoice.id().value());
    problem.setProperty("errors", invoice.rejectionReasons());
    return ResponseEntity.unprocessableContent().location(location).body(problem);
  }
}
