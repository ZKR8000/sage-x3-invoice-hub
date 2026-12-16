package io.github.zkr8000.invoicehub.x3connector.adapter.in.web;

import io.github.zkr8000.invoicehub.contracts.PurchaseOrderView;
import io.github.zkr8000.invoicehub.x3connector.application.port.in.FindPurchaseOrderUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read side used by invoice-matching, with a service token. Not exposed by the gateway. */
@RestController
@RequestMapping("/internal/v1/purchase-orders")
@Validated
@Tag(name = "Purchase orders (internal)", description = "Purchase orders read from Sage X3")
class PurchaseOrderController {

  private final FindPurchaseOrderUseCase findPurchaseOrder;

  PurchaseOrderController(FindPurchaseOrderUseCase findPurchaseOrder) {
    this.findPurchaseOrder = findPurchaseOrder;
  }

  @GetMapping("/{orderNumber}")
  @PreAuthorize("hasRole('SERVICE')")
  @Operation(summary = "Read a purchase order with received and invoiced quantities")
  PurchaseOrderView get(@PathVariable @Pattern(regexp = "[A-Za-z0-9_-]{1,30}") String orderNumber) {
    return findPurchaseOrder.find(orderNumber);
  }
}
