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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FiltersTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-10T10:00:45+05:00"), ZoneId.of("Asia/Yekaterinburg"));

    private final OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", "ORD-1 PAID 3490.00 руб."));

    private List<Filter> chain() {
        return List.of(
                new RequestIdFilter(() -> "req-7"),
                new AccessLogFilter(CLOCK, line -> {}),
                new ApiKeyFilter(Set.of("key-1")),
                new RateLimitFilter(CLOCK, 2));
    }

    @Test
    void requestIdFromHeader() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Request-Id", "custom-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        new SimpleFilterChain(List.of(new RequestIdFilter(() -> "req-7")), servlet).doFilter(request, response);
        assertThat(request.getAttribute("requestId")).isEqualTo("custom-1");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("custom-1");
    }

    @Test
    void requestIdGenerated() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        new SimpleFilterChain(List.of(new RequestIdFilter(() -> "req-7")), servlet).doFilter(request, response);
        assertThat(request.getAttribute("requestId")).isEqualTo("req-7");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-7");
    }

    @Test
    void apiKeyMissing401() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        new SimpleFilterChain(List.of(new ApiKeyFilter(Set.of("key-1"))), servlet).doFilter(request, response);
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
    }

    @Test
    void apiKeyValidPasses() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", "key-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        new SimpleFilterChain(List.of(new ApiKeyFilter(Set.of("key-1"))), servlet).doFilter(request, response);
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void rateLimitExceeded429() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(CLOCK, 2);
        List<Filter> filters = List.of(new ApiKeyFilter(Set.of("key-1")), filter);
        for (int i = 0; i < 2; i++) {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
            request.addHeader("X-Api-Key", "key-1");
            MockHttpServletResponse response = new MockHttpServletResponse();
            new SimpleFilterChain(filters, servlet).doFilter(request, response);
            assertThat(response.getStatus()).isEqualTo(200);
        }
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", "key-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        new SimpleFilterChain(filters, servlet).doFilter(request, response);
        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getHeader("Retry-After")).isEqualTo("15");
    }

    @Test
    void accessLogWritesLine() throws Exception {
        List<String> lines = new ArrayList<>();
        List<Filter> filters = List.of(
                new RequestIdFilter(() -> "req-7"),
                new AccessLogFilter(CLOCK, lines::add),
                new ApiKeyFilter(Set.of("key-1")));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", "key-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        new SimpleFilterChain(filters, servlet).doFilter(request, response);
        assertThat(lines).containsExactly("10:00:45 GET /orders/ORD-1 200 req-7");
    }

    @Test
    void chainCannotBeTraversedTwice() throws Exception {
        SimpleFilterChain chain = new SimpleFilterChain(List.of(), servlet);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        chain.doFilter(request, response);
        assertThatThrownBy(() -> chain.doFilter(request, response))
                .isInstanceOf(IllegalStateException.class);
    }
}
