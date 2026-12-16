package io.github.zkr8000.invoicehub.web;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.zkr8000.invoicehub.messaging.CorrelationId;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class CorrelationIdFilterTest {

  private final CorrelationIdFilter filter = new CorrelationIdFilter();

  @Test
  void keepsAValidIdForTheRequestAndEchoesIt() throws Exception {
    var request = new MockHttpServletRequest();
    request.addHeader(CorrelationId.HEADER, "abc-123");
    var response = new MockHttpServletResponse();
    var seen = new AtomicReference<String>();

    filter.doFilter(request, response, new MockFilterChain(new RecordingServlet(seen)));

    assertThat(seen.get()).isEqualTo("abc-123");
    assertThat(response.getHeader(CorrelationId.HEADER)).isEqualTo("abc-123");
    assertThat(MDC.get(CorrelationId.MDC_KEY)).isNull();
  }

  @Test
  void replacesAnIdThatCouldForgeLogLines() throws Exception {
    var request = new MockHttpServletRequest();
    request.addHeader(CorrelationId.HEADER, "abc\r\nERROR forged");
    var response = new MockHttpServletResponse();
    var seen = new AtomicReference<String>();

    filter.doFilter(request, response, new MockFilterChain(new RecordingServlet(seen)));

    assertThat(seen.get()).matches("[0-9a-f-]{36}");
    assertThat(response.getHeader(CorrelationId.HEADER)).isEqualTo(seen.get());
  }

  /** Records the correlation id visible while the request is handled. */
  private static final class RecordingServlet extends jakarta.servlet.http.HttpServlet {
    private final transient AtomicReference<String> seen;

    RecordingServlet(AtomicReference<String> seen) {
      this.seen = seen;
    }

    @Override
    protected void service(
        jakarta.servlet.http.HttpServletRequest request,
        jakarta.servlet.http.HttpServletResponse response) {
      seen.set(MDC.get(CorrelationId.MDC_KEY));
    }
  }
}
