package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class FilterPipelineTest {

    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-12-10T05:00:45Z"), ZoneId.of("Asia/Yekaterinburg"));

    private final OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", "ORD-1 PAID 3490.00 руб."));
    private final List<String> log = new ArrayList<>();
    private final List<Filter> filters = List.of(
            new AccessLogFilter(CLOCK, log::add),
            new RequestIdFilter(() -> "req-7"),
            new ApiKeyFilter(Set.of("secret")),
            new RateLimitFilter(CLOCK, 1));

    @Test
    void полная_цепочка_пускает_известный_ключ() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", "secret");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new SimpleFilterChain(filters, servlet).doFilter(request, response);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-7");
        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 200 req-7");
    }

    @Test
    void без_ключа_журнал_пишет_401() throws ServletException, IOException {
        MockHttpServletResponse response = new MockHttpServletResponse();

        new SimpleFilterChain(filters, servlet)
                .doFilter(new MockHttpServletRequest("GET", "/orders/ORD-1"), response);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 401 req-7");
    }
}
