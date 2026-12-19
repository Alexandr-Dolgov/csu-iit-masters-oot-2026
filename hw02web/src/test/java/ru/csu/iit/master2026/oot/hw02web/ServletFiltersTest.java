package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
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

class ServletFiltersTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Yekaterinburg");

    @Test
    void passesRequestInOrderAndRejectsSecondPass() throws Exception {
        var request = request("valid");
        request.addHeader("X-Request-Id", "req-7");
        var response = new MockHttpServletResponse();
        List<String> log = new ArrayList<>();
        Clock clock = at("10:00:45");
        var chain = new SimpleFilterChain(List.of(
                new RequestIdFilter(() -> { throw new AssertionError("ID already provided"); }),
                new AccessLogFilter(clock, log::add),
                new ApiKeyFilter(Set.of("valid")),
                new RateLimitFilter(clock, 1)
        ), new OrdersServlet(Map.of("ORD-1", "ORD-1 PAID")));

        chain.doFilter(request, response);

        assertThat(response.getContentAsString()).isEqualTo("ORD-1 PAID");
        assertThat(request.getAttribute("requestId")).isEqualTo("req-7");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-7");
        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 200 req-7");
        assertThatThrownBy(() -> chain.doFilter(request, response)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsMissingAndUnknownKeysAndLogsTheResponse() throws Exception {
        for (String key : new String[]{null, "unknown"}) {
            var next = new MockFilterChain();
            var response = new MockHttpServletResponse();
            List<String> log = new ArrayList<>();
            var filter = new RequestIdFilter(() -> "generated");
            filter.doFilter(request(key), response, (req, res) ->
                    new AccessLogFilter(at("10:00:45"), log::add).doFilter(req, res, (r, s) ->
                            new ApiKeyFilter(Set.of("valid")).doFilter(r, s, next)));

            assertThat(response.getStatus()).isEqualTo(401);
            assertThat(response.getContentAsString()).isEqualTo("Нужен ключ API");
            assertThat(response.getHeader("X-Request-Id")).isEqualTo("generated");
            assertThat(next.getRequest()).isNull();
            assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 401 generated");
        }
    }

    @Test
    void limitsEachKeyAndResetsAtTheMinuteBoundary() throws Exception {
        class TestClock extends Clock {
            Clock fixed = at("10:00:45");

            @Override
            public ZoneId getZone() {
                return fixed.getZone();
            }

            @Override
            public Clock withZone(ZoneId zone) {
                return fixed.withZone(zone);
            }

            @Override
            public Instant instant() {
                return fixed.instant();
            }
        }
        var clock = new TestClock();
        var limiter = new RateLimitFilter(clock, 1);

        assertThat(apply(limiter, "a").getStatus()).isEqualTo(200);
        assertThat(apply(limiter, "b").getStatus()).isEqualTo(200);
        var rejected = apply(limiter, "a");
        assertThat(rejected.getStatus()).isEqualTo(429);
        assertThat(rejected.getHeader("Retry-After")).isEqualTo("15");
        clock.fixed = at("10:00:59");
        assertThat(apply(limiter, "a").getHeader("Retry-After")).isEqualTo("1");
        clock.fixed = at("10:01:00");
        assertThat(apply(limiter, "a").getStatus()).isEqualTo(200);
    }

    @Test
    void logs500AndPropagatesOriginalException() {
        var failure = new ServletException("Ошибка сервлета");
        List<String> log = new ArrayList<>();
        var filter = new AccessLogFilter(at("10:00:45"), log::add);

        assertThatThrownBy(() -> filter.doFilter(request(null), new MockHttpServletResponse(),
                (req, res) -> { throw failure; })).isSameAs(failure);
        assertThat(log).containsExactly("10:00:45 GET /orders/ORD-1 500 -");
    }

    private static MockHttpServletResponse apply(RateLimitFilter filter, String key) throws Exception {
        var response = new MockHttpServletResponse();
        var next = new MockFilterChain();
        filter.doFilter(request(key), response, next);
        assertThat(next.getRequest() != null).isEqualTo(response.getStatus() == 200);
        return response;
    }

    private static MockHttpServletRequest request(String key) {
        var request = new MockHttpServletRequest("GET", "/orders/ORD-1");
        if (key != null) {
            request.addHeader("X-Api-Key", key);
        }
        return request;
    }

    private static Clock at(String time) {
        return Clock.fixed(Instant.parse("2026-12-10T" + time + "+05:00"), ZONE);
    }
}
