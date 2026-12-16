package io.github.zkr8000.invoicehub.x3connector.adapter.out.x3;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Sage X3 representations as the REST API of a folder returns them. Field names are the Sage X3
 * field codes; only the fields the hub reads are declared, the rest are ignored. They must be
 * checked against the representations published by the target folder before going live.
 */
final class X3Resources {

  private X3Resources() {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  record PurchaseOrder(
      @JsonProperty("POHNUM") String number,
      @JsonProperty("BPSNUM") String supplierCode,
      @JsonProperty("BUY") String buyerCode,
      @JsonProperty("CUR") String currency,
      @JsonProperty("LINES") List<PurchaseOrderLine> lines) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  record PurchaseOrderLine(
      @JsonProperty("POPLIN") int lineNumber,
      @JsonProperty("ITMREF") String itemCode,
      @JsonProperty("NETPRI") BigDecimal netPrice,
      @JsonProperty("QTYUOM") BigDecimal orderedQuantity,
      @JsonProperty("RCPQTYUOM") BigDecimal receivedQuantity,
      @JsonProperty("INVQTYUOM") BigDecimal invoicedQuantity) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  record Supplier(
      @JsonProperty("BPSNUM") String code,
      @JsonProperty("BPSNAM") String name,
      @JsonProperty("CRN") String siren) {}

  @JsonInclude(JsonInclude.Include.NON_NULL)
  record PurchaseInvoice(
      @JsonProperty("BPR") String supplierCode,
      @JsonProperty("BPRVCR") String supplierReference,
      @JsonProperty("BPRDAT") LocalDate supplierDocumentDate,
      @JsonProperty("DUDDAT") LocalDate dueDate,
      @JsonProperty("CUR") String currency,
      @JsonProperty("AMTNOT") BigDecimal totalExclVat,
      @JsonProperty("AMTATI") BigDecimal totalInclVat,
      @JsonProperty("LINES") List<PurchaseInvoiceLine> lines) {}

  @JsonInclude(JsonInclude.Include.NON_NULL)
  record PurchaseInvoiceLine(
      @JsonProperty("ITMREF") String itemCode,
      @JsonProperty("QTYUOM") BigDecimal quantity,
      @JsonProperty("NETPRI") BigDecimal netPrice,
      @JsonProperty("VACITM") String taxCode,
      @JsonProperty("POHNUM") String orderNumber,
      @JsonProperty("POPLIN") Integer orderLineNumber) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  record CreatedDocument(@JsonProperty("NUM") String number) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  record Page<T>(@JsonProperty("$resources") List<T> resources) {}

  /** Error body of the Sage X3 REST API: one or more diagnoses. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record Diagnoses(@JsonProperty("$diagnoses") List<Diagnosis> diagnoses) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  record Diagnosis(
      @JsonProperty("$severity") String severity, @JsonProperty("$message") String message) {}
}
