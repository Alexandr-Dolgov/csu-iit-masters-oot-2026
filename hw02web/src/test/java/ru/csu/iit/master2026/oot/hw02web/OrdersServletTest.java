package ru.csu.iit.master2026.oot.hw02web;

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

class FiltersTest {

    private static final Clock CLOCK_10_00_45 = Clock.fixed(
            Instant.parse("2026-12-10T05:00:45Z"), ZoneId.of("Asia/Yekaterinburg"));

    private final OrdersServlet servlet = new OrdersServlet(Map.of("ORD-1", "ORD-1 PAID 3490.00 руб."));

    @Test
    void RequestIdFilter_берёт_заголовок_или_генерирует() throws Exception {
        List<String> ids = new ArrayList<>();
        RequestIdFilter filter = new RequestIdFilter(() -> "req-7");

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Request-Id", "from-client");
        MockHttpServletResponse response = new MockHttpServletResponse();
        new SimpleFilterChain(List.of(filter), servlet).doFilter(request, response);

        assertThat(request.getAttribute("requestId")).isEqualTo("from-client");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("from-client");
    }

    @Test
    void ApiKeyFilter_без_ключа_401_и_сервлет_не_вызван() throws Exception {
        ApiKeyFilter filter = new ApiKeyFilter(Set.of("secret"));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        new SimpleFilterChain(List.of(filter), servlet).doFilter(request, response);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
    }

    @Test
    void RateLimitFilter_сверх_лимита_429_и_RetryAfter() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(CLOCK_10_00_45, 1);
        ApiKeyFilter apiKey = new ApiKeyFilter(Set.of("secret"));

        MockHttpServletRequest first = new MockHttpServletRequest("GET", "/orders/ORD-1");
        first.addHeader("X-Api-Key", "secret");
        new SimpleFilterChain(List.of(apiKey, filter), servlet)
                .doFilter(first, new MockHttpServletResponse());

        MockHttpServletRequest second = new MockHttpServletRequest("GET", "/orders/ORD-1");
        second.addHeader("X-Api-Key", "secret");
        MockHttpServletResponse response = new MockHttpServletResponse();
        new SimpleFilterChain(List.of(apiKey, filter), servlet).doFilter(second, response);

        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getHeader("Retry-After")).isEqualTo("15");
    }

    @Test
    void AccessLogFilter_пишет_строку_после_обработки() throws Exception {
        List<String> logs = new ArrayList<>();
        AccessLogFilter filter = new AccessLogFilter(CLOCK_10_00_45, logs::add);
        RequestIdFilter requestId = new RequestIdFilter(() -> "req-7");

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        new SimpleFilterChain(List.of(requestId, filter), servlet).doFilter(request, response);

        assertThat(logs).containsExactly("10:00:45 GET /orders/ORD-1 200 req-7");
    }

    @Test
    void SimpleFilterChain_повторный_doFilter_исключение() throws Exception {
        SimpleFilterChain chain = new SimpleFilterChain(List.of(), servlet);
        chain.doFilter(new MockHttpServletRequest("GET", "/orders/ORD-1"), new MockHttpServletResponse());

        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                        chain.doFilter(new MockHttpServletRequest("GET", "/orders/ORD-1"), new MockHttpServletResponse()))
                .isInstanceOf(IllegalStateException.class);
    }
}