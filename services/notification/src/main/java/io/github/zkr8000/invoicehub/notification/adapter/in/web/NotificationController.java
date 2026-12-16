package io.github.zkr8000.invoicehub.notification.adapter.in.web;

import io.github.zkr8000.invoicehub.notification.application.port.in.FindNotificationsUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications", description = "E-mails sent or waiting about an invoice")
class NotificationController {

  private final FindNotificationsUseCase find;

  NotificationController(FindNotificationsUseCase find) {
    this.find = find;
  }

  @GetMapping
  @PreAuthorize("hasAnyRole('AP_CLERK', 'ADMIN')")
  @Operation(summary = "List the notifications of an invoice")
  List<NotificationResponse> forInvoice(@RequestParam UUID invoiceId) {
    return find.forInvoice(invoiceId).stream().map(NotificationResponse::of).toList();
  }
}
