package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FilterChainTest {

    private final Clock clock = Clock.fixed(
            Instant.parse("2026-12-10T10:00:45Z"),
            ZoneOffset.UTC
    );

    private MockHttpServletRequest request(String key) {
        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/orders/ORD-1");

        if (key != null) {
            request.addHeader("X-Api-Key", key);
        }

        return request;
    }

    private OrdersServlet servlet() {
        return new OrdersServlet(
                Map.of("ORD-1", "ORD-1 PAID 3490.00 руб.")
        );
    }

    @Test
    void generatesRequestIdWhenMissing() throws Exception {
        var request = request("valid");
        var response = new MockHttpServletResponse();

        var chain = new SimpleFilterChain(
                List.of(new RequestIdFilter(() -> "req-7")),
                servlet()
        );

        chain.doFilter(request, response);

        assertThat(request.getAttribute("requestId"))
                .isEqualTo("req-7");

        assertThat(response.getHeader("X-Request-Id"))
                .isEqualTo("req-7");

        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void preservesExistingRequestId() throws Exception {
        var request = request("valid");
        request.addHeader("X-Request-Id", "client-123");

        var response = new MockHttpServletResponse();

        var chain = new SimpleFilterChain(
                List.of(new RequestIdFilter(() -> "generated")),
                servlet()
        );

        chain.doFilter(request, response);

        assertThat(request.getAttribute("requestId"))
                .isEqualTo("client-123");

        assertThat(response.getHeader("X-Request-Id"))
                .isEqualTo("client-123");
    }

    @Test
    void rejectsInvalidApiKeyAndLogsResponse() throws Exception {
        var request = request("wrong");
        var response = new MockHttpServletResponse();

        List<String> logs = new ArrayList<>();

        var chain = new SimpleFilterChain(
                List.of(
                        new RequestIdFilter(() -> "req-7"),
                        new AccessLogFilter(clock, logs::add),
                        new ApiKeyFilter(Set.of("valid"))
                ),
                servlet()
        );

        chain.doFilter(request, response);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString())
                .isEqualTo("Нужен ключ API");

        assertThat(logs).containsExactly(
                "10:00:45 GET /orders/ORD-1 401 req-7"
        );
    }

    @Test
    void limitsRequestsPerKey() throws Exception {
        var limit = new RateLimitFilter(clock, 2);

        var first = new MockHttpServletResponse();
        new SimpleFilterChain(List.of(limit), servlet())
                .doFilter(request("key-1"), first);

        var second = new MockHttpServletResponse();
        new SimpleFilterChain(List.of(limit), servlet())
                .doFilter(request("key-1"), second);

        var third = new MockHttpServletResponse();
        new SimpleFilterChain(List.of(limit), servlet())
                .doFilter(request("key-1"), third);

        var otherKey = new MockHttpServletResponse();
        new SimpleFilterChain(List.of(limit), servlet())
                .doFilter(request("key-2"), otherKey);

        assertThat(first.getStatus()).isEqualTo(200);
        assertThat(second.getStatus()).isEqualTo(200);

        assertThat(third.getStatus()).isEqualTo(429);
        assertThat(third.getHeader("Retry-After"))
                .isEqualTo("15");

        assertThat(otherKey.getStatus()).isEqualTo(200);
    }

    @Test
    void logsFailureAndRethrowsException() {
        List<String> logs = new ArrayList<>();

        var filter = new AccessLogFilter(clock, logs::add);

        var request = request("valid");
        var response = new MockHttpServletResponse();

        assertThatThrownBy(() ->
                filter.doFilter(request, response, (req, res) -> {
                    throw new ServletException("Ошибка");
                }))
                .isInstanceOf(ServletException.class);

        assertThat(logs).containsExactly(
                "10:00:45 GET /orders/ORD-1 500 -"
        );
    }

    @Test
    void cannotReuseCompletedChain() throws Exception {
        var chain = new SimpleFilterChain(
                List.of(),
                servlet()
        );

        chain.doFilter(
                request("valid"),
                new MockHttpServletResponse()
        );

        assertThatThrownBy(() ->
                chain.doFilter(
                        request("valid"),
                        new MockHttpServletResponse()
                ))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void resetsLimitAtNextMinute() throws Exception {
        var fixed = new java.util.concurrent.atomic.AtomicReference<>(
                Clock.fixed(
                        Instant.parse("2026-12-10T10:00:59Z"),
                        ZoneOffset.UTC)
        );

        Clock testClock = new Clock() {
            @Override
            public ZoneId getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(ZoneId zone) {
                return fixed.get().withZone(zone);
            }

            @Override
            public Instant instant() {
                return fixed.get().instant();
            }
        };

        var limit = new RateLimitFilter(testClock, 1);

        var first = new MockHttpServletResponse();
        new SimpleFilterChain(List.of(limit), servlet())
                .doFilter(request("key-1"), first);

        var second = new MockHttpServletResponse();
        new SimpleFilterChain(List.of(limit), servlet())
                .doFilter(request("key-1"), second);

        assertThat(first.getStatus()).isEqualTo(200);
        assertThat(second.getStatus()).isEqualTo(429);
        assertThat(second.getHeader("Retry-After")).isEqualTo("1");

        fixed.set(Clock.fixed(
                Instant.parse("2026-12-10T10:01:00Z"),
                ZoneOffset.UTC));

        var nextMinute = new MockHttpServletResponse();
        new SimpleFilterChain(List.of(limit), servlet())
                .doFilter(request("key-1"), nextMinute);

        assertThat(nextMinute.getStatus()).isEqualTo(200);
    }
}