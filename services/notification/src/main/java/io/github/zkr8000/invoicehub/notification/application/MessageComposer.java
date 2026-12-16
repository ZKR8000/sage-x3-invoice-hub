package io.github.zkr8000.invoicehub.notification.application;

import io.github.zkr8000.invoicehub.contracts.InvoiceDisputedV1;
import io.github.zkr8000.invoicehub.contracts.InvoicePostingFailedV1;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.UUID;

/** Plain French text: the readers are buyers and accountants of a French company. */
public class MessageComposer {

  /** Subject and body of one e-mail. */
  public record Message(String subject, String body) {}

  private static final Locale FRENCH = Locale.FRANCE;

  public Message dispute(UUID invoiceId, InvoiceDisputedV1 event, String note) {
    var body = new StringBuilder();
    body.append("Bonjour,\n\n")
        .append("La facture ")
        .append(event.invoiceNumber())
        .append(" du fournisseur SIREN ")
        .append(event.supplierSiren())
        .append(" ne correspond pas à la commande ou à la réception.\n\n");
    for (InvoiceDisputedV1.Discrepancy d : event.discrepancies()) {
      body.append("- ").append(describe(d)).append('\n');
    }
    body.append("\nMerci d'accepter ou de refuser cette facture dans le hub (référence ")
        .append(invoiceId)
        .append(").\n");
    if (note != null) {
      body.append('\n').append(note).append('\n');
    }
    body.append("\nInvoice Hub\n");
    return new Message(
        "Facture " + event.invoiceNumber() + " en litige, décision attendue", body.toString());
  }

  public Message postingRefused(UUID invoiceId, InvoicePostingFailedV1 event) {
    String body =
        "Bonjour,\n\n"
            + "Sage X3 a refusé la facture "
            + event.invoiceNumber()
            + " du fournisseur SIREN "
            + event.supplierSiren()
            + ".\n\n"
            + "Motif : "
            + event.reason()
            + "\n"
            + "Message de Sage X3 : "
            + (event.x3Message() == null ? "aucun" : event.x3Message())
            + "\n"
            + "Acheteur : "
            + (event.buyerCode() == null ? "inconnu" : event.buyerCode())
            + "\n\n"
            + "La facture n'est pas comptabilisée. Référence dans le hub : "
            + invoiceId
            + ".\n\nInvoice Hub\n";
    return new Message("Facture " + event.invoiceNumber() + " refusée par Sage X3", body);
  }

  private static String describe(InvoiceDisputedV1.Discrepancy d) {
    String line = d.lineNumber() == null ? "Facture" : "Ligne " + d.lineNumber();
    return switch (d.kind()) {
      case PRICE_ABOVE_TOLERANCE ->
          line
              + " : prix "
              + decimal(d.actual(), 2)
              + " au lieu de "
              + decimal(d.expected(), 2)
              + " (écart "
              + decimal(d.variancePercent(), 2)
              + " %)";
      case QUANTITY_ABOVE_RECEIVED ->
          line
              + " : quantité facturée "
              + decimal(d.actual(), 0)
              + ", réceptionnée non facturée "
              + decimal(d.expected(), 0);
      case SUPPLIER_MISMATCH -> line + " : la commande est passée à un autre fournisseur";
      case ORDER_NOT_FOUND -> line + " : commande introuvable dans Sage X3";
      case ORDER_LINE_NOT_FOUND -> line + " : ligne de commande introuvable";
      case NO_ORDER_REFERENCE -> line + " : aucune référence de commande";
    };
  }

  /** French notation, at least {@code minDecimals} decimals and at most four. */
  private static String decimal(BigDecimal value, int minDecimals) {
    if (value == null) {
      return "?";
    }
    NumberFormat format = NumberFormat.getNumberInstance(FRENCH);
    format.setMinimumFractionDigits(minDecimals);
    format.setMaximumFractionDigits(4);
    return format.format(value);
  }
}
