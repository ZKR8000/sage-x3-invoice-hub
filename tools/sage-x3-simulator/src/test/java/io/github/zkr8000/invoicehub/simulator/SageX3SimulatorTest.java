package io.github.zkr8000.invoicehub.simulator;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class SageX3SimulatorTest {

  private static final String FOLDER = "/api1/x3/erp/DEMO";
  private static final String BASIC = "Basic aHViOmh1Yi1wYXNzd29yZA==";

  @Autowired private MockMvc mvc;
  @Autowired private Folder folder;
  @Autowired private Chaos chaos;

  @AfterEach
  void reset() {
    folder.reset();
    chaos.apply(new Chaos.Settings(0, 0));
  }

  /** The connector's gateway tests are served these same documents. */
  @Test
  void answersWithTheDocumentsTheConnectorIsTestedAgainst() throws Exception {
    mvc.perform(auth(get(FOLDER + "/PORDER('CF26000123')")))
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(resource("contracts/x3/PORDER-CF26000123.json"), JsonCompareMode.STRICT));
    mvc.perform(auth(get(FOLDER + "/BPSUPPLIER('F0001')")))
        .andExpect(status().isOk())
        .andExpect(
            content().json(resource("contracts/x3/BPSUPPLIER-F0001.json"), JsonCompareMode.STRICT));
  }

  @Test
  void createsAnInvoiceThenFindsItAndRefusesItTwice() throws Exception {
    mvc.perform(
            auth(post(FOLDER + "/PINVOICE"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(invoice("100")))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.NUM").value("FAF2611-000001"));

    mvc.perform(
            auth(get(FOLDER + "/PINVOICE"))
                .queryParam("where", "BPR eq 'F0001' and BPRVCR eq 'FA-2026-0042'"))
        .andExpect(jsonPath("$.$resources[0].NUM").value("FAF2611-000001"));
    mvc.perform(auth(get(FOLDER + "/PORDER('CF26000123')")))
        .andExpect(jsonPath("$.LINES[0].INVQTYUOM").value(100));
    mvc.perform(
            auth(post(FOLDER + "/PINVOICE"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(invoice("100")))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.$diagnoses[0].$message", containsString("déjà saisie")));
  }

  @Test
  void refusesMoreThanWasReceived() throws Exception {
    mvc.perform(
            auth(post(FOLDER + "/PINVOICE"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(invoice("101")))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.$diagnoses[0].$message", containsString("quantité facturée supérieure")));
  }

  @Test
  void asksForCredentials() throws Exception {
    mvc.perform(get(FOLDER + "/PORDER('CF26000123')"))
        .andExpect(status().isUnauthorized())
        .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE));
  }

  @Test
  void canBeTakenDownForADemo() throws Exception {
    mvc.perform(
            put("/simulator/chaos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"failureRate\":1.0,\"latencyMs\":0}"))
        .andExpect(status().isOk());

    mvc.perform(auth(get(FOLDER + "/PORDER('CF26000123')")))
        .andExpect(status().isServiceUnavailable());
  }

  @Test
  void unknownOrderAndFolderAreNotFound() throws Exception {
    mvc.perform(auth(get(FOLDER + "/PORDER('CF00000000')"))).andExpect(status().isNotFound());
    mvc.perform(auth(get("/api1/x3/erp/PROD/PORDER('CF26000123')")))
        .andExpect(status().isNotFound());
  }

  private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request) {
    return request.header(HttpHeaders.AUTHORIZATION, BASIC);
  }

  private static String invoice(String quantity) {
    return """
    {"BPR":"F0001","BPRVCR":"FA-2026-0042","BPRDAT":"2026-11-20","DUDDAT":"2026-12-20",
     "CUR":"EUR","AMTNOT":125.00,"AMTATI":150.00,
     "LINES":[{"ITMREF":"EMB-0001","QTYUOM":%s,"NETPRI":1.25,"VACITM":"NOR",
               "POHNUM":"CF26000123","POPLIN":1000}]}
    """
        .formatted(quantity);
  }

  private static String resource(String path) throws IOException {
    try (InputStream in = SageX3SimulatorTest.class.getClassLoader().getResourceAsStream(path)) {
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
  }
}
