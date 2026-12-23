package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;

class FiltersTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-10T05:00:45Z"), ZoneOffset.ofHours(5));
    private final List<String> log = new ArrayList<>();
    private final OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", "PAID"));
    private final List<Filter> filters = List.of(new RequestIdFilter(() -> "req-7"),
            new AccessLogFilter(clock, log::add), new ApiKeyFilter(Set.of("one", "two")),
            new RateLimitFilter(clock, 1));

    private MockHttpServletResponse send(String key) throws Exception {
        var request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        if (key != null) {
            request.addHeader("X-Api-Key", key);
        }
        var response = new MockHttpServletResponse();
        new SimpleFilterChain(filters, servlet).doFilter(request, response);
        return response;
    }

    @Test
    void rejectsMissingAndUnknownKeysBeforeServlet() throws Exception {
        var response = send(null);
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-7");
        assertThat(send("wrong").getStatus()).isEqualTo(401);
        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 401 req-7",
                "10:00:45 GET /orders/ORD-1 401 req-7");
    }

    @Test
    void limitsEachKeyAndLogsFinalStatus() throws Exception {
        assertThat(send("one").getContentAsString()).isEqualTo("PAID");
        var rejected = send("one");
        assertThat(rejected.getStatus()).isEqualTo(429);
        assertThat(rejected.getHeader("Retry-After")).isEqualTo("15");
        assertThat(rejected.getContentAsString()).isEmpty();
        assertThat(send("two").getStatus()).isEqualTo(200);
        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 200 req-7",
                "10:00:45 GET /orders/ORD-1 429 req-7", "10:00:45 GET /orders/ORD-1 200 req-7");
    }

    @Test
    void reusesIncomingIdAndLogsNotFound() throws Exception {
        var request = new MockHttpServletRequest("GET", "/orders/unknown");
        request.addHeader("X-Request-Id", "existing");
        var response = new MockHttpServletResponse();
        new MockFilterChain(servlet, new RequestIdFilter(() -> { throw new AssertionError(); }),
                new AccessLogFilter(clock, log::add)).doFilter(request, response);
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("existing");
        assertThat(log).containsExactly("10:00:45 GET /orders/unknown 404 existing");
    }

    @Test
    void logsFailureAndPropagatesOriginalException() {
        var failure = new ServletException("Ошибка");
        var filter = new AccessLogFilter(clock, log::add);
        assertThatThrownBy(() -> filter.doFilter(new MockHttpServletRequest("GET", "/orders/ORD-1"),
                new MockHttpServletResponse(), (req, res) -> { throw failure; })).isSameAs(failure);
        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 500 -");
    }

    @Test
    void cannotReachServletTwice() throws Exception {
        var chain = new SimpleFilterChain(List.of(), servlet);
        var request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        var response = new MockHttpServletResponse();
        chain.doFilter(request, response);
        assertThatIllegalStateException().isThrownBy(() -> chain.doFilter(request, response));
        assertThat(response.getContentAsString()).isEqualTo("PAID");
    }
}
