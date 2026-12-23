package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class FiltersIntegrationTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-22T10:00:45Z"), ZoneOffset.UTC);
    private final List<String> log = new ArrayList<>();
    private final CountingServlet servlet = new CountingServlet();
    private final List<Filter> filters = List.of(
            new RequestIdFilter(() -> "req-auto"),
            new AccessLogFilter(clock, log::add),
            new ApiKeyFilter(Set.of("secret")),
            new RateLimitFilter(clock, 1));


    private static MockHttpServletRequest request(String key) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        if (key != null) {
            request.addHeader("X-Api-Key", key);
        }
        return request;
    }

    private MockHttpServletResponse execute(MockHttpServletRequest request) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        new SimpleFilterChain(filters, servlet).doFilter(request, response);
        return response;
    }

    @Test
    void успешный_запрос_логируется_а_лишний_получает_429() throws Exception {
        MockHttpServletRequest first = request("secret");
        first.addHeader("X-Request-Id", "req-7");
        MockHttpServletResponse firstResponse = execute(first);

        MockHttpServletRequest second = request("secret");
        second.addHeader("X-Request-Id", "req-8");
        MockHttpServletResponse secondResponse = execute(second);

        assertThat(firstResponse.getStatus()).isEqualTo(200);
        assertThat(firstResponse.getContentAsString()).isEqualTo("ok");
        assertThat(firstResponse.getHeader("X-Request-Id")).isEqualTo("req-7");
        assertThat(first.getAttribute("requestId")).isEqualTo("req-7");
        assertThat(secondResponse.getStatus()).isEqualTo(429);
        assertThat(secondResponse.getHeader("Retry-After")).isEqualTo("15");
        assertThat(servlet.calls).isEqualTo(1);
        assertThat(log).containsExactly(
                "10:00:45 GET /orders/ORD-1 200 req-7",
                "10:00:45 GET /orders/ORD-1 429 req-8");
    }

    @Test
    void запрос_без_ключа_тоже_попадает_в_лог_и_не_доходит_до_сервлета() throws Exception {
        MockHttpServletRequest request = request(null);
        request.addHeader("X-Request-Id", "req-9");
        MockHttpServletResponse response = execute(request);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
        assertThat(servlet.calls).isZero();
        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 401 req-9");
    }
}
