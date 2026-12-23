package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class OrdersPipelineTest {

    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-12-21T05:00:45Z"),
            ZoneId.of("Asia/Yekaterinburg"));

    private final List<String> log = new ArrayList<>();
    private final OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", "ORD-1 PAID 3490.00 руб."));
    private final List<Filter> filters = List.of(
            new RequestIdFilter(() -> "req-1"),
            new AccessLogFilter(CLOCK, log::add),
            new ApiKeyFilter(Set.of("ключ-1")),
            new RateLimitFilter(CLOCK, 2));

    @Test
    void успешный_запрос_проходит_всю_цепочку_и_пишется_в_журнал() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", "ключ-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        chain().doFilter(request, response);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).isEqualTo("ORD-1 PAID 3490.00 руб.");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-1");
        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 200 req-1");
    }

    @Test
    void запрос_без_ключа_401_тоже_попадает_в_журнал() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        chain().doFilter(request, response);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-1");
        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 401 req-1");
    }

    @Test
    void запрос_сверх_лимита_429_и_сервлет_не_вызывается() throws Exception {
        for (int i = 0; i < 2; i++) {
            chain().doFilter(request(), new MockHttpServletResponse());
        }

        MockHttpServletResponse limited = new MockHttpServletResponse();
        chain().doFilter(request(), limited);

        assertThat(limited.getStatus()).isEqualTo(429);
        assertThat(limited.getHeader("Retry-After")).isEqualTo("15");
        assertThat(limited.getContentAsString()).isEmpty();
        assertThat(log).containsExactly(
                "10:00:45 GET /orders/ORD-1 200 req-1",
                "10:00:45 GET /orders/ORD-1 200 req-1",
                "10:00:45 GET /orders/ORD-1 429 req-1");
    }

    @Test
    void если_AccessLog_после_ApiKey_то_401_не_попадает_в_журнал() throws Exception {
        SimpleFilterChain chain = new SimpleFilterChain(List.of(
                new RequestIdFilter(() -> "req-1"),
                new ApiKeyFilter(Set.of("ключ-1")),
                new AccessLogFilter(CLOCK, log::add)), servlet);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        chain.doFilter(request, response);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-1");
        assertThat(log).isEmpty();
    }

    @Test
    void если_RateLimit_перед_ApiKey_то_лимит_считает_запросы_без_ключа() throws Exception {
        RateLimitFilter rateLimit = new RateLimitFilter(CLOCK, 2);
        List<Filter> brokenFilters = List.of(rateLimit, new ApiKeyFilter(Set.of("ключ-1")));

        for (int i = 0; i < 2; i++) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            new SimpleFilterChain(brokenFilters, servlet)
                    .doFilter(new MockHttpServletRequest("GET", "/orders/ORD-1"), response);
            assertThat(response.getStatus()).isEqualTo(401);
        }

        MockHttpServletResponse limited = new MockHttpServletResponse();
        new SimpleFilterChain(brokenFilters, servlet)
                .doFilter(new MockHttpServletRequest("GET", "/orders/ORD-1"), limited);

        assertThat(limited.getStatus()).isEqualTo(429);
        assertThat(limited.getContentAsString()).isEmpty();
        assertThat(limited.getHeader("Retry-After")).isEqualTo("15");
    }

    private SimpleFilterChain chain() {
        return new SimpleFilterChain(filters, servlet);
    }

    private static MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", "ключ-1");
        return request;
    }
}
