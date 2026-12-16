package io.github.zkr8000.invoicehub.simulator;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The resources of one folder, in the URL style of the Sage X3 REST API ({@code
 * /api1/x3/erp/{folder}/{CLASS}('{key}')}). Field codes follow Sage X3; only the fields the hub
 * uses are served.
 */
@RestController
@RequestMapping("/api1/x3/erp/{folder}")
class FolderController {

  private static final Pattern WHERE =
      Pattern.compile("BPR eq '((?:[^']|'')*)' and BPRVCR eq '((?:[^']|'')*)'");

  private final Folder data;
  private final SimulatorProperties properties;

  FolderController(Folder data, SimulatorProperties properties) {
    this.data = data;
    this.properties = properties;
  }

  @GetMapping("/PORDER('{number}')")
  Map<String, Object> purchaseOrder(@PathVariable String folder, @PathVariable String number) {
    checkFolder(folder);
    Folder.Order order =
        data.order(number)
            .orElseThrow(
                () -> new X3Error(HttpStatus.NOT_FOUND, "Commande inexistante : " + number));
    var body = new LinkedHashMap<String, Object>();
    body.put("POHNUM", order.number());
    body.put("POHFCY", order.site());
    body.put("BPSNUM", order.supplierCode());
    body.put("BUY", order.buyerCode());
    body.put("CUR", order.currency());
    body.put("ORDDAT", order.orderDate());
    body.put(
        "LINES",
        order.lines().stream()
            .map(l -> {
              var line = new LinkedHashMap<String, Object>();
              line.put("POPLIN", l.number);
              line.put("ITMREF", l.itemCode);
              line.put("NETPRI", l.netPrice);
              line.put("QTYUOM", l.ordered);
              line.put("RCPQTYUOM", l.received);
              line.put("INVQTYUOM", l.invoiced);
              return line;
            })
            .toList());
    return body;
  }

  @GetMapping("/BPSUPPLIER('{code}')")
  Map<String, Object> supplier(@PathVariable String folder, @PathVariable String code) {
    checkFolder(folder);
    Folder.Supplier supplier =
        data.supplier(code)
            .orElseThrow(
                () -> new X3Error(HttpStatus.NOT_FOUND, "Fournisseur inexistant : " + code));
    var body = new LinkedHashMap<String, Object>();
    body.put("BPSNUM", supplier.code());
    body.put("BPSNAM", supplier.name());
    body.put("CRN", supplier.siren());
    body.put("CRY", supplier.country());
    return body;
  }

  /** Only the query the hub sends is understood: by supplier and supplier reference. */
  @GetMapping("/PINVOICE")
  Map<String, Object> purchaseInvoices(@PathVariable String folder, @RequestParam String where) {
    checkFolder(folder);
    Matcher m = WHERE.matcher(where);
    if (!m.matches()) {
      throw new X3Error(HttpStatus.BAD_REQUEST, "Filtre non supporté par le simulateur : " + where);
    }
    String supplier = m.group(1).replace("''", "'");
    String reference = m.group(2).replace("''", "'");
    return Map.of(
        "$resources",
        data.invoice(supplier, reference).stream().map(i -> Map.of("NUM", i.number())).toList());
  }

  @PostMapping("/PINVOICE")
  ResponseEntity<Map<String, Object>> createPurchaseInvoice(
      @PathVariable String folder, @RequestBody PurchaseInvoice invoice) {
    checkFolder(folder);
    List<Folder.InvoicedLine> lines = check(invoice);
    Folder.Invoice created =
        data.add(
            invoice.supplierCode(), invoice.supplierReference(), invoice.documentDate(), lines);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("NUM", created.number()));
  }

  @ExceptionHandler(X3Error.class)
  ResponseEntity<Map<String, Object>> error(X3Error e) {
    return ResponseEntity.status(e.status()).body(e.body());
  }

  /** The checks Sage X3 makes on a purchase invoice that matter to the hub. */
  private List<Folder.InvoicedLine> check(PurchaseInvoice invoice) {
    var errors = new ArrayList<String>();
    if (invoice.supplierCode() == null || data.supplier(invoice.supplierCode()).isEmpty()) {
      errors.add("Fournisseur inexistant : " + invoice.supplierCode());
    }
    if (invoice.supplierReference() == null || invoice.supplierReference().isBlank()) {
      errors.add("Référence fournisseur obligatoire");
    } else {
      data.invoice(invoice.supplierCode(), invoice.supplierReference())
          .ifPresent(i -> errors.add("Facture fournisseur déjà saisie : " + i.number()));
    }
    if (invoice.documentDate() == null
        || invoice.documentDate().isBefore(properties.firstOpenDate())) {
      errors.add("Date hors période comptable ouverte : " + invoice.documentDate());
    }
    var lines = new ArrayList<Folder.InvoicedLine>();
    List<PurchaseInvoiceLine> invoiceLines = invoice.lines() == null ? List.of() : invoice.lines();
    if (invoiceLines.isEmpty()) {
      errors.add("Aucune ligne");
    }
    for (int i = 0; i < invoiceLines.size(); i++) {
      PurchaseInvoiceLine line = invoiceLines.get(i);
      String at = "Ligne " + (i + 1) + " : ";
      if (!Folder.TAX_CODES.contains(line.taxCode())) {
        errors.add(at + "code taxe inexistant " + line.taxCode());
      }
      var order = data.order(line.orderNumber());
      if (order.isEmpty()) {
        errors.add(at + "commande inexistante " + line.orderNumber());
        continue;
      }
      if (!order.get().supplierCode().equals(invoice.supplierCode())) {
        errors.add(at + "la commande " + line.orderNumber() + " est d'un autre fournisseur");
      }
      var orderLine =
          line.orderLine() == null ? null : order.get().line(line.orderLine()).orElse(null);
      if (orderLine == null) {
        errors.add(at + "ligne de commande inexistante " + line.orderLine());
        continue;
      }
      BigDecimal open = orderLine.received.subtract(orderLine.invoiced);
      if (line.quantity() == null || line.quantity().compareTo(open) > 0) {
        errors.add(
            at
                + "quantité facturée supérieure à la quantité réceptionnée non facturée ("
                + open.toPlainString()
                + ")");
      }
      lines.add(new Folder.InvoicedLine(line.orderNumber(), line.orderLine(), line.quantity()));
    }
    if (!errors.isEmpty()) {
      throw new X3Error(HttpStatus.BAD_REQUEST, errors);
    }
    return lines;
  }

  private void checkFolder(String folder) {
    if (!properties.folder().equals(folder)) {
      throw new X3Error(HttpStatus.NOT_FOUND, "Dossier inexistant : " + folder);
    }
  }

  record PurchaseInvoice(
      @JsonProperty("BPR") String supplierCode,
      @JsonProperty("BPRVCR") String supplierReference,
      @JsonProperty("BPRDAT") LocalDate documentDate,
      @JsonProperty("DUDDAT") LocalDate dueDate,
      @JsonProperty("CUR") String currency,
      @JsonProperty("AMTNOT") BigDecimal totalExclVat,
      @JsonProperty("AMTATI") BigDecimal totalInclVat,
      @JsonProperty("LINES") List<PurchaseInvoiceLine> lines) {}

  record PurchaseInvoiceLine(
      @JsonProperty("ITMREF") String itemCode,
      @JsonProperty("QTYUOM") BigDecimal quantity,
      @JsonProperty("NETPRI") BigDecimal netPrice,
      @JsonProperty("VACITM") String taxCode,
      @JsonProperty("POHNUM") String orderNumber,
      @JsonProperty("POPLIN") Integer orderLine) {}
}
