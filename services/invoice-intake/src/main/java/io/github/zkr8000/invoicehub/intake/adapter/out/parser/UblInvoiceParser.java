package io.github.zkr8000.invoicehub.intake.adapter.out.parser;

import io.github.zkr8000.invoicehub.intake.application.UnreadableInvoiceException;
import io.github.zkr8000.invoicehub.intake.application.port.out.InvoiceDocumentParser;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceContent;
import io.github.zkr8000.invoicehub.intake.domain.InvoiceLine;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.xml.namespace.NamespaceContext;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/**
 * Reads an invoice in UBL 2.1, one of the three formats of the French e-invoicing reform (with
 * UN/CEFACT CII and Factur-X), following the EN 16931 semantic model.
 *
 * <p>The order reference is read at document level ({@code cac:OrderReference}) and the order line
 * on each invoice line ({@code cac:OrderLineReference/cbc:LineID}).
 */
public class UblInvoiceParser implements InvoiceDocumentParser {

  static final String INVOICE_NS = "urn:oasis:names:specification:ubl:schema:xsd:Invoice-2";
  static final String CBC_NS =
      "urn:oasis:names:specification:ubl:schema:xsd:CommonBasicComponents-2";
  static final String CAC_NS =
      "urn:oasis:names:specification:ubl:schema:xsd:CommonAggregateComponents-2";

  private static final Map<String, String> NAMESPACES =
      Map.of("inv", INVOICE_NS, "cbc", CBC_NS, "cac", CAC_NS);

  @Override
  public InvoiceContent parse(byte[] document) {
    Document xml = read(document);
    if (!INVOICE_NS.equals(xml.getDocumentElement().getNamespaceURI())
        || !"Invoice".equals(xml.getDocumentElement().getLocalName())) {
      throw new UnreadableInvoiceException("Not a UBL 2.1 Invoice document");
    }
    try {
      XPath xpath = newXPath();
      Node root = xml.getDocumentElement();
      String orderNumber = text(xpath, root, "cac:OrderReference/cbc:ID");
      return new InvoiceContent(
          text(
              xpath,
              root,
              "cac:AccountingSupplierParty/cac:Party/cac:PartyLegalEntity/cbc:CompanyID"),
          text(
              xpath,
              root,
              "cac:AccountingSupplierParty/cac:Party/cac:PartyLegalEntity/cbc:RegistrationName"),
          text(
              xpath,
              root,
              "cac:AccountingCustomerParty/cac:Party/cac:PartyLegalEntity/cbc:CompanyID"),
          text(xpath, root, "cbc:ID"),
          date(xpath, root, "cbc:IssueDate"),
          date(xpath, root, "cbc:DueDate"),
          text(xpath, root, "cbc:DocumentCurrencyCode"),
          decimal(xpath, root, "cac:LegalMonetaryTotal/cbc:TaxExclusiveAmount"),
          decimal(xpath, root, "cac:TaxTotal/cbc:TaxAmount"),
          decimal(xpath, root, "cac:LegalMonetaryTotal/cbc:TaxInclusiveAmount"),
          lines(xpath, root, orderNumber));
    } catch (XPathExpressionException e) {
      throw new IllegalStateException("Invalid XPath expression in the UBL mapping", e);
    }
  }

  private static Document read(byte[] document) {
    if (document == null || document.length == 0) {
      throw new UnreadableInvoiceException("Empty document");
    }
    try {
      return SecureXml.parse(document);
    } catch (SAXException | IOException e) {
      throw new UnreadableInvoiceException("Malformed XML: " + e.getMessage(), e);
    } catch (ParserConfigurationException e) {
      throw new IllegalStateException("XML parser cannot be configured securely", e);
    }
  }

  private static List<InvoiceLine> lines(XPath xpath, Node root, String orderNumber)
      throws XPathExpressionException {
    NodeList nodes = (NodeList) xpath.evaluate("cac:InvoiceLine", root, XPathConstants.NODESET);
    var lines = new ArrayList<InvoiceLine>(nodes.getLength());
    for (int i = 0; i < nodes.getLength(); i++) {
      Node line = nodes.item(i);
      String orderLine = text(xpath, line, "cac:OrderLineReference/cbc:LineID");
      lines.add(
          new InvoiceLine(
              integer(text(xpath, line, "cbc:ID"), "line id"),
              text(xpath, line, "cac:Item/cac:SellersItemIdentification/cbc:ID"),
              text(xpath, line, "cac:Item/cbc:Name"),
              decimal(xpath, line, "cbc:InvoicedQuantity"),
              decimal(xpath, line, "cac:Price/cbc:PriceAmount"),
              decimal(xpath, line, "cbc:LineExtensionAmount"),
              decimal(xpath, line, "cac:Item/cac:ClassifiedTaxCategory/cbc:Percent"),
              orderNumber,
              orderLine == null ? null : integer(orderLine, "order line id")));
    }
    return lines;
  }

  private static String text(XPath xpath, Node context, String expression)
      throws XPathExpressionException {
    String value = (String) xpath.evaluate(expression, context, XPathConstants.STRING);
    return value == null || value.isBlank() ? null : value.strip();
  }

  private static BigDecimal decimal(XPath xpath, Node context, String expression)
      throws XPathExpressionException {
    String value = text(xpath, context, expression);
    if (value == null) {
      return null;
    }
    try {
      return new BigDecimal(value);
    } catch (NumberFormatException e) {
      throw new UnreadableInvoiceException("Not a number in " + expression + ": " + value, e);
    }
  }

  private static LocalDate date(XPath xpath, Node context, String expression)
      throws XPathExpressionException {
    String value = text(xpath, context, expression);
    if (value == null) {
      return null;
    }
    try {
      return LocalDate.parse(value);
    } catch (DateTimeParseException e) {
      throw new UnreadableInvoiceException("Not a date in " + expression + ": " + value, e);
    }
  }

  private static int integer(String value, String what) {
    try {
      return Integer.parseInt(value);
    } catch (NumberFormatException e) {
      throw new UnreadableInvoiceException("Not a whole number for " + what + ": " + value, e);
    }
  }

  private static XPath newXPath() {
    XPath xpath = XPathFactory.newInstance().newXPath();
    xpath.setNamespaceContext(
        new NamespaceContext() {
          @Override
          public String getNamespaceURI(String prefix) {
            return NAMESPACES.get(prefix);
          }

          @Override
          public String getPrefix(String namespaceUri) {
            return null;
          }

          @Override
          public Iterator<String> getPrefixes(String namespaceUri) {
            return List.<String>of().iterator();
          }
        });
    return xpath;
  }
}
