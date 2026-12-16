package io.github.zkr8000.invoicehub.intake.adapter.out.parser;

import static io.github.zkr8000.invoicehub.intake.InvoiceFixtures.resource;
import static io.github.zkr8000.invoicehub.intake.InvoiceFixtures.validContent;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.zkr8000.invoicehub.intake.application.UnreadableInvoiceException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class UblInvoiceParserTest {

  private final UblInvoiceParser parser = new UblInvoiceParser();

  @Test
  void readsEveryFieldOfAUblInvoice() {
    var content = parser.parse(resource("invoices/valid-invoice.xml"));

    assertThat(content)
        .usingRecursiveComparison()
        .ignoringFields("lines.description")
        .withEqualsForType((a, b) -> a.compareTo(b) == 0, java.math.BigDecimal.class)
        .isEqualTo(validContent());
    assertThat(content.lines().getFirst().description())
        .isEqualTo("Carton double cannelure 60x40x40");
  }

  @Test
  void refusesADocumentTypeDeclarationSoThatExternalEntitiesCannotBeRead() {
    String xxe =
        """
        <?xml version="1.0"?>
        <!DOCTYPE foo [ <!ENTITY xxe SYSTEM "file:///etc/passwd"> ]>
        <Invoice xmlns="urn:oasis:names:specification:ubl:schema:xsd:Invoice-2">&xxe;</Invoice>
        """;

    assertThatThrownBy(() -> parser.parse(xxe.getBytes(StandardCharsets.UTF_8)))
        .isInstanceOf(UnreadableInvoiceException.class)
        .hasMessageContaining("Malformed XML");
  }

  @Test
  void refusesAnotherKindOfXmlDocument() {
    byte[] creditNote =
        "<CreditNote xmlns=\"urn:oasis:names:specification:ubl:schema:xsd:CreditNote-2\"/>"
            .getBytes(StandardCharsets.UTF_8);

    assertThatThrownBy(() -> parser.parse(creditNote))
        .isInstanceOf(UnreadableInvoiceException.class)
        .hasMessage("Not a UBL 2.1 Invoice document");
  }

  @Test
  void refusesAnAmountThatIsNotANumber() {
    String xml =
        new String(resource("invoices/valid-invoice.xml"), StandardCharsets.UTF_8)
            .replace(
                ">195.00</cbc:TaxExclusiveAmount>",
                ">cent quatre-vingt-quinze</cbc:TaxExclusiveAmount>");

    assertThatThrownBy(() -> parser.parse(xml.getBytes(StandardCharsets.UTF_8)))
        .isInstanceOf(UnreadableInvoiceException.class)
        .hasMessageContaining("TaxExclusiveAmount");
  }

  @Test
  void refusesAnEmptyDocument() {
    assertThatThrownBy(() -> parser.parse(new byte[0]))
        .isInstanceOf(UnreadableInvoiceException.class);
  }
}
