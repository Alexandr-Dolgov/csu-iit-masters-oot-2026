package ru.csu.iit.master2026.oot.hw02web;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitFilterTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-22T10:00:45Z"), ZoneOffset.UTC);

    private static MockHttpServletResponse request(RateLimitFilter filter, String key) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", key);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }

    @Test
    void сверх_лимита_429_с_Retry_After_и_сервлет_не_вызван() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(clock, 2);
        MockHttpServletResponse first = request(filter, "secret");
        MockHttpServletResponse second = request(filter, "secret");
        MockHttpServletResponse third = request(filter, "secret");
        CountingServlet servlet = new CountingServlet();
        MockFilterChain blocked = new MockFilterChain(servlet);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        request.addHeader("X-Api-Key", "secret");
        filter.doFilter(request, new MockHttpServletResponse(), blocked);

        assertThat(first.getStatus()).isEqualTo(200);
        assertThat(second.getStatus()).isEqualTo(200);
        assertThat(third.getStatus()).isEqualTo(429);
        assertThat(third.getHeader("Retry-After")).isEqualTo("15");
        assertThat(blocked.getRequest()).isNull();
        assertThat(servlet.calls).isZero();
    }

    @Test
    void у_другого_ключа_свой_лимит() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(clock, 1);

        assertThat(request(filter, "secret").getStatus()).isEqualTo(200);
        assertThat(request(filter, "other").getStatus()).isEqualTo(200);
        assertThat(request(filter, "secret").getStatus()).isEqualTo(429);
    }
}
